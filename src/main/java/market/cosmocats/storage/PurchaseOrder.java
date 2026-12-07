package market.cosmocats.storage;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import market.cosmocats.domain.Order;
import market.cosmocats.domain.OrderLine;
import org.hibernate.annotations.NaturalId;

@Entity
@Table(name = "purchase_order")
public class PurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "order_ids")
    @SequenceGenerator(name = "order_ids", sequenceName = "purchase_order_seq", allocationSize = 1)
    private Long id;

    @NaturalId
    @Column(nullable = false, updatable = false, length = 64)
    private String reference;
    private Instant placedAt;

    @ElementCollection
    @CollectionTable(name = "order_line", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "position")
    private List<OrderLine> lines = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "order_cat", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "position")
    @Column(name = "cat_name")
    private List<String> catNames = new ArrayList<>();

    protected PurchaseOrder() {}

    public PurchaseOrder(String reference, Instant placedAt, Order order) {
        this(reference, placedAt, order, List.of());
    }

    public PurchaseOrder(String reference, Instant placedAt, Order order, List<String> catNames) {
        this.reference = reference;
        this.placedAt = placedAt;
        replaceLines(order);
        this.catNames.addAll(catNames);
    }

    public void replaceLines(Order order) {
        lines.clear();
        lines.addAll(order.lines());
    }

    public Order toOrder() {
        return new Order(lines);
    }

    public Long getId() {
        return id;
    }
}
