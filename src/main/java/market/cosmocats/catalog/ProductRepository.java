package market.cosmocats.catalog;

import java.util.Optional;
import java.util.UUID;
import market.cosmocats.domain.Product;

public interface ProductRepository {
    void insert(Product product);
    Optional<Product> find(UUID id);
    Page<Product> page(int page, int size);
    boolean replace(Product product);
    void delete(UUID id);
}
