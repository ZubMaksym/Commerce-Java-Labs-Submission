package market.cosmocats.storage;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import market.cosmocats.catalog.Page;
import market.cosmocats.catalog.ProductRepository;
import market.cosmocats.domain.Product;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
class PostgresProductRepository implements ProductRepository {
    private final ProductRows rows;
    private final EntityManager entities;

    PostgresProductRepository(ProductRows rows, EntityManager entities) {
        this.rows = rows;
        this.entities = entities;
    }

    public void insert(Product product) {
        entities.persist(new ProductRow(product));
    }

    public Optional<Product> find(UUID id) {
        return rows.findById(id).map(ProductRow::toProduct);
    }

    public Page<Product> page(int page, int size) {
        long total = rows.count();
        if ((long) page * size >= total) {
            return new Page<>(List.of(), page, size, total);
        }
        var content = rows.findAllByOrderByIdAsc(PageRequest.of(page, size))
                .stream().map(ProductRow::toProduct).toList();
        return new Page<>(content, page, size, total);
    }

    public boolean replace(Product product) {
        return rows.replace(product.id(), product.name(), product.category().name(),
                product.price(), product.sellerEmail()) == 1;
    }

    public void delete(UUID id) {
        rows.remove(id);
    }
}
