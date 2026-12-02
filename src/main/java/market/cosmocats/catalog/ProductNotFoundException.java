package market.cosmocats.catalog;

import java.util.UUID;

public final class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(UUID id) {
        super("Product " + id + " does not exist.");
    }
}
