package market.cosmocats.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record Product(UUID id, String name, Category category, BigDecimal price, String sellerEmail) {
    public Product {
        Objects.requireNonNull(id);
        Objects.requireNonNull(category);
        Objects.requireNonNull(sellerEmail);
        if (name == null || name.isBlank() || price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("A product requires a name and a positive price.");
        }
    }
}
