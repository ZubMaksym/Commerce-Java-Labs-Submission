package market.cosmocats.catalog;

import java.util.UUID;

public record ProductSales(UUID productId, String name, long unitsSold) {}
