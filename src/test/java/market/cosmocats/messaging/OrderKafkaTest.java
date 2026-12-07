package market.cosmocats.messaging;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import market.cosmocats.storage.Orders;
import org.apache.avro.generic.GenericRecord;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.kafka.properties[schema.registry.url]=mock://order-kafka-test",
        "spring.liquibase.contexts=demo"
})
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = OrderPlaced.TOPIC)
@DirtiesContext
@Testcontainers
class OrderKafkaTest {
    private static final String PRODUCT = "00000000-0000-4000-8000-000000000001";

    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry props) {
        props.add("spring.datasource.url", postgres::getJdbcUrl);
        props.add("spring.datasource.username", postgres::getUsername);
        props.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired Orders orders;
    @Autowired JdbcTemplate db;
    @Autowired EmbeddedKafkaBroker broker;
    @Autowired KafkaTemplate<String, GenericRecord> kafka;

    @Test
    void publishesAvroThenPersistsTheOrderAndIgnoresRedelivery() throws Exception {
        var factory = new DefaultKafkaConsumerFactory<String, GenericRecord>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "order-event-probe",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaAvroDeserializer.class,
                "schema.registry.url", "mock://order-kafka-test"));

        try (var probe = factory.createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(probe, OrderPlaced.TOPIC);
            var accepted = mvc.perform(orderRequest(PRODUCT, "2"))
                    .andExpect(request().asyncStarted()).andReturn();
            var response = mvc.perform(asyncDispatch(accepted))
                    .andExpect(status().isAccepted()).andExpect(jsonPath("$.orderId").isString())
                    .andReturn().getResponse().getContentAsString();

            var message = KafkaTestUtils.getSingleRecord(probe, OrderPlaced.TOPIC, Duration.ofSeconds(15));
            String id = message.key();
            var event = message.value();
            assertThat(response).contains(id);
            assertThat(event.get("orderId").toString()).isEqualTo(id);
            assertThat(event.get("catNames").toString()).contains("Murka", "Sirius");
            assertThat(event.get("totalInCents")).isEqualTo(1700L);
            var items = (Iterable<?>) event.get("items");
            var item = (GenericRecord) items.iterator().next();
            assertThat(item.get("productId").toString()).isEqualTo(PRODUCT);
            assertThat(item.get("quantity")).isEqualTo(2);
            assertThat(item.get("unitPriceInCents")).isEqualTo(850L);

            kafka.send(OrderPlaced.TOPIC, id, event).get(10, TimeUnit.SECONDS);
            // A later record on this partition proves the listener moved past the replay.
            String later = UUID.randomUUID().toString();
            event.put("orderId", later);
            kafka.send(OrderPlaced.TOPIC, later, event).get(10, TimeUnit.SECONDS);
            await().atMost(Duration.ofSeconds(15)).until(() -> orders.existsByReference(later));

            var stored = orders.findByReference(id).orElseThrow();
            assertThat(stored.toOrder().total()).isEqualByComparingTo("17.00");
            assertThat(stored.toOrder().lines()).singleElement()
                    .satisfies(line -> assertThat(line.quantity()).isEqualTo(2));
            assertThat(db.queryForList("select cat_name from order_cat where order_id = ? order by position",
                    String.class, stored.getId())).containsExactly("Murka", "Sirius");
            assertThat(db.queryForObject("select count(*) from purchase_order where reference = ?",
                    Long.class, id)).isEqualTo(1L);
        }
    }

    @Test
    void rejectsInvalidItemsAndUnknownProductsBeforePublishing() throws Exception {
        mvc.perform(orderRequest(PRODUCT, "0")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("items[0].quantity"));
        mvc.perform(orderRequest(PRODUCT, "1.5")).andExpect(status().isBadRequest());
        mvc.perform(orderRequest(UUID.randomUUID().toString(), "1")).andExpect(status().isNotFound());
    }

    private static MockHttpServletRequestBuilder orderRequest(String productId, String quantity) {
        return post("/api/orders").contentType("application/json").content("""
                {"catNames":["Murka","Sirius"],"items":[{"productId":"%s","quantity":%s}]}
                """.formatted(productId, quantity));
    }
}
