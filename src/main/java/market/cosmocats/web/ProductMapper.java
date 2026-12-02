package market.cosmocats.web;

import java.util.UUID;
import market.cosmocats.domain.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {
    public Product toProduct(UUID id, ProductInput input) {
        return new Product(id, input.name(), input.category(), input.price(), input.sellerEmail());
    }

    public ProductDto toProductDto(Product product) {
        return new ProductDto(product.id(), product.name(), product.category(), product.price(), product.sellerEmail());
    }
}
