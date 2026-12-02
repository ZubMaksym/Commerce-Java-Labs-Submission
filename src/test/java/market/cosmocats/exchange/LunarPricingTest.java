package market.cosmocats.exchange;

import java.math.BigDecimal;
import java.util.UUID;
import market.cosmocats.catalog.ProductNotFoundException;
import market.cosmocats.catalog.ProductService;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Product;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class LunarPricingTest {
    private final RestClient.Builder client = RestClient.builder();
    private final MockRestServiceServer exchange = MockRestServiceServer.bindTo(client).build();
    private final ProductService products = mock(ProductService.class);
    private final LunarPricing pricing = new LunarPricing(products, client, "http://exchange.example");

    @Test
    void roundsAHalfCentToTheEvenCent() {
        UUID id = UUID.randomUUID();
        when(products.find(id)).thenReturn(new Product(id, "Star spool", Category.TOYS,
                new BigDecimal("8.50"), "pilot@space.example"));
        exchange.expect(requestTo("http://exchange.example/rates/GCR/LCR"))
                .andRespond(withSuccess("{\"rate\":1.25}", MediaType.APPLICATION_JSON));
        var quote = pricing.quote(id);
        assertThat(quote.productId()).isEqualTo(id);
        assertThat(quote.currency()).isEqualTo("LCR");
        assertThat(quote.amount()).isEqualByComparingTo("10.62");
        exchange.verify();
    }

    @Test
    void missingProductDoesNotRequestAnExchangeRate() {
        UUID id = UUID.randomUUID();
        when(products.find(id)).thenThrow(new ProductNotFoundException(id));
        assertThatThrownBy(() -> pricing.quote(id)).isInstanceOf(ProductNotFoundException.class);
        exchange.verify();
    }
}
