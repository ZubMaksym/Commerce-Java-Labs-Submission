package market.cosmocats.domain;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public record OrderLine(UUID productId, BigDecimal unitPrice, int quantity) {
    public OrderLine {
        Objects.requireNonNull(productId);
        if (unitPrice.signum() <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("Price and quantity must be positive.");
        }
    }

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
