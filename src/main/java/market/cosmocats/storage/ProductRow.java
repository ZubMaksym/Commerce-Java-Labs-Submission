package market.cosmocats.storage;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Product;

@Entity
@Table(name = "product")
class ProductRow {
    @Id
    private UUID id;
    private String name;
    @Column(name = "category_code")
    private String categoryCode;
    private BigDecimal price;
    private String sellerEmail;

    protected ProductRow() {}

    ProductRow(Product product) {
        id = product.id();
        name = product.name();
        categoryCode = product.category().name();
        price = product.price();
        sellerEmail = product.sellerEmail();
    }

    Product toProduct() {
        return new Product(id, name, Category.valueOf(categoryCode), price, sellerEmail);
    }
}
