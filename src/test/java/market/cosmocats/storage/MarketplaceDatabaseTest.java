package market.cosmocats.storage;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import market.cosmocats.catalog.ProductNotFoundException;
import market.cosmocats.catalog.ProductService;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Order;
import market.cosmocats.domain.OrderLine;
import market.cosmocats.domain.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import market.cosmocats.catalog.ProductSales;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties = "spring.liquibase.contexts=demo")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@Import({PostgresProductRepository.class, ProductService.class})
class MarketplaceDatabaseTest {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", postgres::getJdbcUrl);
        properties.add("spring.datasource.username", postgres::getUsername);
        properties.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired ProductService products;
    @Autowired ProductRows rows;
    @Autowired Categories categories;
    @Autowired Orders orders;
    @Autowired EntityManager entities;

    private static final UUID YARN = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID MILK = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final Instant TODAY = Instant.parse("2026-01-10T00:00:00Z");

    private Product product(UUID id, String name, Category category) {
        return new Product(id, name, category, new BigDecimal("4.20"), "seller@cosmo.example");
    }

    private OrderLine line(UUID productId, int quantity) {
        return new OrderLine(productId, new BigDecimal("4.20"), quantity);
    }

    private PurchaseOrder place(String reference, Instant at, OrderLine... lines) {
        return orders.saveAndFlush(new PurchaseOrder(reference, at, new Order(List.of(lines))));
    }

    @Test
    void productsPersistChangesAndDeletingTwiceLeavesTheProductAbsent() {
        UUID id = UUID.randomUUID();
        var initial = product(id, "Galaxy ball", Category.TOYS);
        products.create(initial);
        rows.flush();
        entities.clear();
        assertThat(products.find(id)).isEqualTo(initial);
        var changed = product(id, "Comet ribbon", Category.EQUIPMENT);
        products.update(changed);
        entities.clear();
        assertThat(products.find(id)).isEqualTo(changed);
        products.delete(id);
        products.delete(id);
        assertThatThrownBy(() -> products.find(id)).isInstanceOf(ProductNotFoundException.class);
        assertThatThrownBy(() -> products.update(initial)).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void pagesMatchTheSeedOrderAndHandleAnOffsetLargerThanAnInteger() {
        assertThat(products.list(0, 1).content()).extracting(Product::id).containsExactly(YARN);
        assertThat(products.list(1, 1).content()).extracting(Product::id).containsExactly(MILK);
        var empty = products.list(Integer.MAX_VALUE, 100);
        assertThat(empty.content()).isEmpty();
        assertThat(empty.totalElements()).isEqualTo(2);
    }

    @Test
    void onlyDuplicateNamesInTheSameCategoryConflict() {
        products.create(product(UUID.randomUUID(), "Comet Yarn", Category.FOOD));
        rows.flush();
        products.create(product(UUID.randomUUID(), "Comet Yarn", Category.TOYS));
        assertThatThrownBy(rows::flush).isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining("uq_product_category_name");
    }

    @Test
    void categoryCrudUsesTheStableCode() {
        categories.deleteById("EQUIPMENT");
        categories.flush();
        assertThat(categories.findById("EQUIPMENT")).isEmpty();
        categories.saveAndFlush(new CategoryRow(Category.EQUIPMENT, "Tools"));
        entities.clear();
        assertThat(categories.findById("EQUIPMENT").orElseThrow().getLabel()).isEqualTo("Tools");
        categories.saveAndFlush(new CategoryRow(Category.EQUIPMENT, "Flight equipment"));
        entities.clear();
        assertThat(categories.findById("EQUIPMENT").orElseThrow().getLabel()).isEqualTo("Flight equipment");
    }

    @Test
    void orderCanBeReadByNaturalIdUpdatedAndDeletedWithItsLines() {
        String reference = "PO-2026-0042";
        var order = place(reference, TODAY, line(YARN, 3));
        assertThat(order.getId()).isPositive();
        entities.clear();
        var loaded = orders.findByReference(reference).orElseThrow();
        assertThat(loaded.toOrder().total()).isEqualByComparingTo("12.60");
        loaded.replaceLines(new Order(List.of(line(MILK, 1))));
        orders.flush();
        entities.clear();
        assertThat(orders.findByReference(reference).orElseThrow().toOrder().lines()).containsExactly(line(MILK, 1));
        orders.deleteById(order.getId());
        orders.flush();
        assertThat(orders.findByReference(reference)).isEmpty();
        assertThat(orders.topProductsSince(TODAY, PageRequest.of(0, 5))).isEmpty();
    }

    @Test
    void orderReferencesAreUnique() {
        String reference = "PO-2026-0042";
        place(reference, TODAY, line(MILK, 1));
        assertThatThrownBy(() -> place(reference, TODAY, line(YARN, 1)))
                .isInstanceOf(DataIntegrityViolationException.class).hasStackTraceContaining("uq_order_reference");
    }

    @Test
    void aSoldProductCannotBeDeleted() {
        place("PO-SOLD", TODAY, line(YARN, 1));
        assertThatThrownBy(() -> products.delete(YARN)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void invalidSecondLineRollsBackTheWholeOrder() {
        String reference = "PO-2026-0042";
        assertThatThrownBy(() -> place(reference, TODAY, line(YARN, 1), line(UUID.randomUUID(), 1)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(orders.findByReference(reference)).isEmpty();
    }

    @Test
    void duplicateProductIdCannotOverwriteTheOriginal() {
        products.create(product(YARN, "Comet replacement", Category.TOYS));
        assertThatThrownBy(rows::flush).isInstanceOf(DataIntegrityViolationException.class)
                .hasStackTraceContaining("product_pkey");
    }

    @Test
    void popularityRanksPurchasedUnitsInTheRequestedPeriod() {
        place("PO-OLD", TODAY.minusSeconds(1), line(MILK, 100));
        place("PO-FIRST", TODAY, line(YARN, 2), line(MILK, 3));
        place("PO-SECOND", TODAY.plusSeconds(1), line(YARN, 2));
        entities.clear();
        var report = orders.topProductsSince(TODAY, PageRequest.of(0, 5));
        assertThat(report).extracting(ProductSales::productId, ProductSales::name,
                        ProductSales::unitsSold)
                .containsExactly(tuple(YARN, "Comet Yarn", 4L), tuple(MILK, "Galaxy Milk", 3L));
        assertThat(orders.topProductsSince(TODAY, PageRequest.of(0, 1))).hasSize(1);
    }
}
