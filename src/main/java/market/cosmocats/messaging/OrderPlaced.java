package market.cosmocats.messaging;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import market.cosmocats.domain.Order;
import market.cosmocats.domain.OrderLine;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;
import org.springframework.core.io.ClassPathResource;

record OrderPlaced(String orderId, Instant placedAt, List<String> catNames, Order order) {
    static final String TOPIC = "order-placed";
    private static final Schema SCHEMA = loadSchema();
    private static final Schema ITEM = SCHEMA.getField("items").schema().getElementType();

    private static Schema loadSchema() {
        try (var input = new ClassPathResource("avro/order-placed.avsc").getInputStream()) {
            return new Schema.Parser().parse(input);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot load the order-placed schema", ex);
        }
    }

    GenericRecord toAvro() {
        var event = new GenericData.Record(SCHEMA);
        event.put("orderId", orderId);
        event.put("placedAtEpochMillis", placedAt.toEpochMilli());
        event.put("catNames", catNames);
        event.put("items", order.lines().stream().map(OrderPlaced::toAvroItem).toList());
        event.put("totalInCents", cents(order.total()));
        return event;
    }

    private static GenericRecord toAvroItem(OrderLine line) {
        var item = new GenericData.Record(ITEM);
        item.put("productId", line.productId().toString());
        item.put("quantity", line.quantity());
        item.put("unitPriceInCents", cents(line.unitPrice()));
        return item;
    }

    static OrderPlaced fromAvro(GenericRecord event) {
        var names = ((Collection<?>) event.get("catNames")).stream().map(Object::toString).toList();
        var items = ((Collection<?>) event.get("items")).stream()
                .map(GenericRecord.class::cast).map(OrderPlaced::toOrderLine).toList();
        var order = new Order(items);
        if (cents(order.total()) != (long) event.get("totalInCents")) {
            throw new IllegalArgumentException("Order total does not match its items");
        }
        return new OrderPlaced(event.get("orderId").toString(),
                Instant.ofEpochMilli((long) event.get("placedAtEpochMillis")), names, order);
    }

    private static OrderLine toOrderLine(GenericRecord item) {
        return new OrderLine(UUID.fromString(item.get("productId").toString()),
                BigDecimal.valueOf((long) item.get("unitPriceInCents"), 2), (int) item.get("quantity"));
    }

    private static long cents(BigDecimal amount) {
        return amount.movePointRight(2).longValueExact();
    }
}
