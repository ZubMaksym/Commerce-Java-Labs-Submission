package market.cosmocats.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import market.cosmocats.catalog.ProductService;
import market.cosmocats.domain.Order;
import market.cosmocats.domain.OrderLine;
import market.cosmocats.messaging.OrderProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class OrderController {
    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final ProductService products;
    private final OrderProducer producer;

    public OrderController(ProductService products, OrderProducer producer) {
        this.products = products;
        this.producer = producer;
    }

    @PostMapping("/api/orders")
    public CompletableFuture<ResponseEntity<Receipt>> place(@Valid @RequestBody Input input) {
        var lines = input.items().stream().map(this::price).toList();
        return producer.sendOrder(new Order(lines), input.catNames()).handle((id, failure) -> {
            if (failure != null) {
                log.warn("Could not publish order-placed", failure);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "The order could not be confirmed by Kafka.");
            }
            return ResponseEntity.accepted().body(new Receipt(id));
        });
    }

    private OrderLine price(Item item) {
        var product = products.find(item.productId());
        return new OrderLine(product.id(), product.price(), item.quantity());
    }

    record Input(@NotNull @Size(min = 1, max = 10) List<@NotBlank @Size(max = 60) String> catNames,
                 @NotNull @Size(min = 1, max = 50) List<@NotNull @Valid Item> items) {}

    record Item(@NotNull UUID productId, @Positive @Max(1000) int quantity) {}

    record Receipt(UUID orderId) {}
}
