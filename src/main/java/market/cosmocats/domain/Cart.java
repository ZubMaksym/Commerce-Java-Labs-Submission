package market.cosmocats.domain;

import java.util.ArrayList;
import java.util.List;

public final class Cart {
    private final List<OrderLine> lines = new ArrayList<>();

    public void add(Product product, int quantity) {
        lines.add(new OrderLine(product.id(), product.price(), quantity));
    }

    public Order checkout() {
        Order order = new Order(lines);
        lines.clear();
        return order;
    }
}
