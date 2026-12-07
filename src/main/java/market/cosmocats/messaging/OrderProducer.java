package market.cosmocats.messaging;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import market.cosmocats.domain.Order;
import org.apache.avro.generic.GenericRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderProducer {
    private final KafkaTemplate<String, GenericRecord> kafka;

    public OrderProducer(KafkaTemplate<String, GenericRecord> kafka) {
        this.kafka = kafka;
    }

    public CompletableFuture<UUID> sendOrder(Order order, List<String> catNames) {
        UUID orderId = UUID.randomUUID();
        var event = new OrderPlaced(orderId.toString(), Instant.now(), catNames, order);
        try {
            return kafka.send(OrderPlaced.TOPIC, event.orderId(), event.toAvro())
                    .thenApply(result -> orderId);
        } catch (org.springframework.kafka.KafkaException | org.apache.kafka.common.KafkaException ex) {
            return CompletableFuture.failedFuture(ex);
        }
    }
}
