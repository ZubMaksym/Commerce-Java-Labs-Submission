package market.cosmocats.storage;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ProductRows extends JpaRepository<ProductRow, UUID> {
    List<ProductRow> findAllByOrderByIdAsc(Pageable page);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
        update ProductRow p set p.name = :name, p.categoryCode = :category,
                                p.price = :price, p.sellerEmail = :email
        where p.id = :id
        """)
    int replace(UUID id, String name, String category, BigDecimal price, String email);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ProductRow p where p.id = :id")
    int remove(UUID id);
}
