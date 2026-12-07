package market.cosmocats.messaging;

import market.cosmocats.storage.Orders;
import market.cosmocats.storage.PurchaseOrder;
import org.apache.avro.generic.GenericRecord;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OrderConsumer {
    private final Orders orders;

    public OrderConsumer(Orders orders) {
        this.orders = orders;
    }

    @KafkaListener(topics = OrderPlaced.TOPIC)
    @Transactional
    public void consumeOrder(ConsumerRecord<String, GenericRecord> message) {
        var event = OrderPlaced.fromAvro(message.value());
        if (!event.orderId().equals(message.key())) {
            throw new IllegalArgumentException("Kafka key must match the order ID");
        }
        if (!orders.existsByReference(event.orderId())) {
            orders.save(new PurchaseOrder(event.orderId(), event.placedAt(), event.order(), event.catNames()));
        }
    }
}
