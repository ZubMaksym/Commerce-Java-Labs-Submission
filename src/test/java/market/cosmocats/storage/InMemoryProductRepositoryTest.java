package market.cosmocats.storage;

import java.math.BigDecimal;
import java.util.UUID;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Product;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class InMemoryProductRepositoryTest {
    private final InMemoryProductRepository repository = new InMemoryProductRepository();

    private Product product(UUID id, String price) {
        return new Product(id, "Comet ribbon", Category.TOYS, new BigDecimal(price), "pilot@cosmo.example");
    }

    @Test
    void replacingAProductPersistsTheNewPrice() {
        UUID id = UUID.randomUUID();
        repository.insert(product(id, "3.15"));
        var replacement = product(id, "4.20");
        assertThat(repository.replace(replacement)).isTrue();
        assertThat(repository.find(id)).contains(replacement);
    }

    @Test
    void duplicateInsertPreservesOriginalPrice() {
        UUID id = UUID.randomUUID();
        Product first = product(id, "2.90");
        repository.insert(first);
        assertThatThrownBy(() -> repository.insert(product(id, "9.90"))).isInstanceOf(IllegalStateException.class);
        assertThat(repository.find(id)).contains(first);
    }

    @Test
    void deleteTwiceLeavesProductAbsent() {
        UUID id = UUID.randomUUID();
        repository.insert(product(id, "1.00"));
        repository.delete(id);
        repository.delete(id);
        assertThat(repository.find(id)).isEmpty();
    }

    @Test
    void pagesFollowCanonicalUuidOrderAcrossTheSignBit() {
        repository.page(0, Integer.MAX_VALUE).content().forEach(p -> repository.delete(p.id()));
        Product last = product(UUID.fromString("80000000-0000-4000-8000-000000000000"), "2.25");
        Product first = product(UUID.fromString("70000000-0000-4000-8000-000000000000"), "2.25");
        repository.insert(last);
        repository.insert(first);
        assertThat(repository.page(0, 1).content()).containsExactly(first);
        var second = repository.page(1, 1);
        assertThat(second.content()).containsExactly(last);
        assertThat(second.totalElements()).isEqualTo(2);
    }

    @Test
    void veryLargeOffsetReturnsEmptyPageWithOriginalTotal() {
        long count = repository.page(0, 1).totalElements();
        var page = repository.page(Integer.MAX_VALUE, 100);
        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(count);
    }
}
