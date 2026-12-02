package market.cosmocats.catalog;

import java.util.UUID;
import market.cosmocats.domain.Product;
import org.springframework.stereotype.Service;

@Service
public class ProductService {
    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    public Product create(Product product) {
        products.insert(product);
        return product;
    }

    public Product find(UUID id) {
        return products.find(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    public Page<Product> list(int page, int size) {
        return products.page(page, size);
    }

    public Product update(Product product) {
        if (!products.replace(product)) {
            throw new ProductNotFoundException(product.id());
        }
        return product;
    }

    public void delete(UUID id) {
        products.delete(id);
    }
}
