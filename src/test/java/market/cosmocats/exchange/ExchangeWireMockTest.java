package market.cosmocats.exchange;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import market.cosmocats.catalog.ProductService;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.*;

class ExchangeWireMockTest {
    private static final String RATE = "/rates/GCR/LCR";
    @RegisterExtension
    static WireMockExtension exchange = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();
    private final UUID id = UUID.randomUUID();

    private LunarPricing pricing(Duration timeout) {
        ProductService products = mock(ProductService.class);
        when(products.find(id)).thenReturn(new Product(id, "Galaxy milk", Category.FOOD,
                new BigDecimal("7.15"), "shop@space.example"));
        var http = new SimpleClientHttpRequestFactory();
        http.setReadTimeout(timeout);
        return new LunarPricing(products, RestClient.builder().requestFactory(http), exchange.baseUrl());
    }

    @Test
    void readsTheRateFromTheExchangeOverHttp() {
        exchange.stubFor(get(RATE).willReturn(okJson("{\"rate\":1.07}")));
        assertThat(pricing(Duration.ofSeconds(5)).quote(id).amount()).isEqualByComparingTo("7.65");
        exchange.verify(1, getRequestedFor(urlEqualTo(RATE)));
    }

    @Test
    void exchangeServerErrorIsReportedAsUnavailable() {
        exchange.stubFor(get(RATE).willReturn(serverError()));
        assertThatThrownBy(() -> pricing(Duration.ofSeconds(5)).quote(id)).isInstanceOf(ExchangeUnavailableException.class);
        exchange.verify(getRequestedFor(urlEqualTo(RATE)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"rate\":0}", "{\"rate\":-1}", "broken-json"})
    void unusableRateCannotProduceAQuote(String body) {
        exchange.stubFor(get(RATE).willReturn(okJson(body)));
        assertThatThrownBy(() -> pricing(Duration.ofSeconds(5)).quote(id)).isInstanceOf(ExchangeUnavailableException.class);
    }

    @Test
    void readTimeoutIsReportedAsUnavailable() {
        exchange.stubFor(get(RATE).willReturn(okJson("{\"rate\":1.07}").withFixedDelay(1500)));
        assertThatThrownBy(() -> pricing(Duration.ofMillis(250)).quote(id)).isInstanceOf(ExchangeUnavailableException.class);
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> exchange.verify(getRequestedFor(urlEqualTo(RATE))));
    }
}
