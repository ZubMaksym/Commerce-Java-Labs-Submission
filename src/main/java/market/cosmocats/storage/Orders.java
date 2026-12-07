package market.cosmocats.storage;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import market.cosmocats.catalog.ProductSales;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface Orders extends JpaRepository<PurchaseOrder, Long> {
    boolean existsByReference(String reference);

    @EntityGraph(attributePaths = "lines")
    Optional<PurchaseOrder> findByReference(String reference);

    @Query("""
        select new market.cosmocats.catalog.ProductSales(p.id, p.name, sum(line.quantity))
        from PurchaseOrder o join o.lines line join ProductRow p on p.id = line.productId
        where o.placedAt >= :since
        group by p.id, p.name
        order by sum(line.quantity) desc, p.id asc
        """)
    List<ProductSales> topProductsSince(Instant since, Pageable page);
}
