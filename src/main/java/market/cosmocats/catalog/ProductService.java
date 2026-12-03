package market.cosmocats.catalog;

import org.springframework.transaction.annotation.Isolation;
import java.util.UUID;
import market.cosmocats.domain.Product;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository products;

    public ProductService(ProductRepository products) {
        this.products = products;
    }

    @Transactional
    public Product create(Product product) {
        products.insert(product);
        return product;
    }

    public Product find(UUID id) {
        return products.find(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page<Product> list(int page, int size) {
        return products.page(page, size);
    }

    @Transactional
    public Product update(Product product) {
        if (!products.replace(product)) {
            throw new ProductNotFoundException(product.id());
        }
        return product;
    }

    @Transactional
    public void delete(UUID id) {
        products.delete(id);
    }
}
