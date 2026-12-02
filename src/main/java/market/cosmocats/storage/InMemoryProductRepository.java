package market.cosmocats.storage;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import market.cosmocats.catalog.Page;
import market.cosmocats.catalog.ProductRepository;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Product;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryProductRepository implements ProductRepository {
    private final Map<UUID, Product> products = new TreeMap<>(Comparator.comparing(UUID::toString));

    public InMemoryProductRepository() {
        seed("00000000-0000-4000-8000-000000000001", "Comet Yarn", Category.TOYS, "8.50");
        seed("00000000-0000-4000-8000-000000000002", "Galaxy Milk", Category.FOOD, "3.25");
    }

    private void seed(String id, String name, Category category, String price) {
        Product product = new Product(UUID.fromString(id), name, category, new BigDecimal(price), "shop@cosmo.example");
        products.put(product.id(), product);
    }

    public synchronized void insert(Product product) {
        if (products.putIfAbsent(product.id(), product) != null) {
            throw new IllegalStateException("Generated product ID collision.");
        }
    }

    public synchronized Optional<Product> find(UUID id) {
        return Optional.ofNullable(products.get(id));
    }

    public synchronized Page<Product> page(int page, int size) {
        var content = products.values().stream().skip((long) page * size).limit(size).toList();
        return new Page<>(content, page, size, products.size());
    }

    public synchronized boolean replace(Product product) {
        return products.replace(product.id(), product) != null;
    }

    public synchronized void delete(UUID id) {
        products.remove(id);
    }
}
