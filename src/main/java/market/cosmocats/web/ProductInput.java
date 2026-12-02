package market.cosmocats.web;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import market.cosmocats.domain.Category;

public record ProductInput(
        @NotBlank @Size(max = 100) @CosmicWordCheck String name,
        @NotNull Category category,
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal price,
        @NotBlank @Email @Size(max = 254) String sellerEmail) {
    public ProductInput {
        if (price != null && price.scale() > 2) {
            price = price.stripTrailingZeros();
        }
    }
}
