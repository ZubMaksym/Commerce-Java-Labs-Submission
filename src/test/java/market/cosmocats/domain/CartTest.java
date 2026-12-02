package market.cosmocats.domain;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class CartTest {
    private final Cart cart = new Cart();
    private final Product milk = new Product(UUID.randomUUID(), "Galaxy Milk", Category.FOOD,
            new BigDecimal("2.35"), "dairy@cosmo.example");

    @Test
    void checkoutTotalsQuantitiesAndKeepsItsOwnSnapshot() {
        cart.add(milk, 3);
        var ribbon = new Product(UUID.randomUUID(), "Comet Ribbon", Category.TOYS,
                new BigDecimal("1.10"), "toys@cosmo.example");
        cart.add(ribbon, 2);
        Order order = cart.checkout();
        cart.add(milk, 1);
        assertThat(order.total()).isEqualByComparingTo("9.25");
        assertThat(cart.checkout().total()).isEqualByComparingTo("2.35");
    }

    @Test
    void cannotCheckoutEmptyCart() {
        assertThatThrownBy(cart::checkout).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void zeroQuantityDoesNotCreateAnOrderLine() {
        assertThatThrownBy(() -> cart.add(milk, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(cart::checkout).isInstanceOf(IllegalArgumentException.class);
    }
}
