package market.cosmocats.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Product;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {
    private final ProductRepository repository = mock(ProductRepository.class);
    private final ProductService catalog = new ProductService(repository);
    private final Product yarn = new Product(UUID.randomUUID(), "Star spool", Category.TOYS,
            new BigDecimal("12.40"), "shop@space.example");

    @Test
    void createsProductWithItsPriceAndId() {
        assertThat(catalog.create(yarn)).isEqualTo(yarn);
        verify(repository).insert(yarn);
    }

    @Test
    void readsStoredProductById() {
        when(repository.find(yarn.id())).thenReturn(Optional.of(yarn));
        assertThat(catalog.find(yarn.id())).isEqualTo(yarn);
    }

    @Test
    void missingProductReportsRequestedId() {
        when(repository.find(yarn.id())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> catalog.find(yarn.id()))
                .isInstanceOf(ProductNotFoundException.class).hasMessageContaining(yarn.id().toString());
    }

    @Test
    void listPreservesWindowAndCatalogueTotal() {
        when(repository.page(2, 1)).thenReturn(new Page<>(List.of(yarn), 2, 1, 7));
        assertThat(catalog.list(2, 1)).isEqualTo(new Page<>(List.of(yarn), 2, 1, 7));
    }

    @Test
    void replacesExistingProduct() {
        when(repository.replace(yarn)).thenReturn(true);
        assertThat(catalog.update(yarn)).isEqualTo(yarn);
        verify(repository).replace(yarn);
    }

    @Test
    void updateCannotCreateMissingProduct() {
        when(repository.replace(yarn)).thenReturn(false);
        assertThatThrownBy(() -> catalog.update(yarn)).isInstanceOf(ProductNotFoundException.class);
        verify(repository, never()).insert(any());
    }

    @Test
    void deletesByRequestedId() {
        catalog.delete(yarn.id());
        verify(repository).delete(yarn.id());
    }
}
