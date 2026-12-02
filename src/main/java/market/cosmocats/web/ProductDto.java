package market.cosmocats.web;

import java.math.BigDecimal;
import java.util.UUID;
import market.cosmocats.domain.Category;

public record ProductDto(UUID id, String name, Category category, BigDecimal price, String sellerEmail) {
}
