package market.cosmocats.exchange;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import market.cosmocats.catalog.ProductService;
import market.cosmocats.domain.Product;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class LunarPricing {
    public record Quote(UUID productId, BigDecimal amount, String currency) {}
    private record Rate(BigDecimal rate) {}

    private final ProductService products;
    private final RestClient exchange;

    public LunarPricing(ProductService products, RestClient.Builder client,
                        @Value("${exchange.base-url}") String baseUrl) {
        this.products = products;
        this.exchange = client.baseUrl(baseUrl).build();
    }

    public Quote quote(UUID id) {
        Product product = products.find(id);
        Rate result;
        try {
            result = exchange.get().uri("/rates/GCR/LCR").retrieve().body(Rate.class);
        } catch (RestClientException ex) {
            throw new ExchangeUnavailableException();
        }
        if (result == null || result.rate() == null || result.rate().signum() <= 0) {
            throw new ExchangeUnavailableException();
        }
        BigDecimal amount = product.price().multiply(result.rate()).setScale(2, RoundingMode.HALF_EVEN);
        return new Quote(id, amount, "LCR");
    }
}
