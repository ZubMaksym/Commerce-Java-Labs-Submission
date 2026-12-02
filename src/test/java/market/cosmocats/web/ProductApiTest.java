package market.cosmocats.web;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import market.cosmocats.catalog.Page;
import market.cosmocats.catalog.ProductNotFoundException;
import market.cosmocats.catalog.ProductService;
import market.cosmocats.domain.Category;
import market.cosmocats.domain.Product;
import market.cosmocats.exchange.ExchangeUnavailableException;
import market.cosmocats.exchange.LunarPricing;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ProductController.class, LunarPriceController.class})
@Import(ProductMapperImpl.class)
class ProductApiTest {
    private static final String URL = "/api/products";
    private static final String TYPES = "https://cosmo-cats.market/errors/";
    private final UUID id = UUID.randomUUID();
    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @MockitoBean ProductService products;
    @MockitoBean LunarPricing pricing;

    private Map<String, Object> validProduct() {
        return new LinkedHashMap<>(Map.of("name", "Comet Ribbon", "category", "TOYS",
                "price", new BigDecimal("8.500"), "sellerEmail", "pilot@space.example"));
    }

    private ResultMatcher problem(int code, String type, String path) {
        return result -> {
            status().is(code).match(result);
            content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON).match(result);
            jsonPath("$.status").value(code).match(result);
            jsonPath("$.type").value(TYPES + type).match(result);
            jsonPath("$.instance").value(path).match(result);
        };
    }

    @Test
    void createReturnsLocationForTheProductActuallyPassedToStorage() throws Exception {
        when(products.create(any())).thenAnswer(returnsFirstArg());
        var result = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(validProduct())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Comet Ribbon"))
                .andExpect(jsonPath("$.price").value(8.5))
                .andReturn();
        UUID assigned = UUID.fromString(json.readTree(result.getResponse().getContentAsString()).get("id").asString());
        assertThat(result.getResponse().getHeader("Location")).isEqualTo(URL + "/" + assigned);
        var saved = org.mockito.ArgumentCaptor.forClass(Product.class);
        verify(products).create(saved.capture());
        assertThat(saved.getValue().id()).isEqualTo(assigned);
        assertThat(saved.getValue().category()).isEqualTo(Category.TOYS);
        assertThat(saved.getValue().sellerEmail()).isEqualTo("pilot@space.example");
        assertThat(saved.getValue().price()).isEqualByComparingTo("8.50");
    }

    static Stream<Arguments> invalidFields() {
        return Stream.of(Arguments.of("name", "Milk"), Arguments.of("name", "Star" + "x".repeat(97)),
                Arguments.of("price", 0), Arguments.of("price", new BigDecimal("0.001")),
                Arguments.of("price", "8.50"), Arguments.of("category", 0),
                Arguments.of("category", "UNKNOWN"), Arguments.of("sellerEmail", "invalid"),
                Arguments.of("id", "client-supplied"));
    }

    @ParameterizedTest
    @MethodSource("invalidFields")
    void invalidFieldIsReportedBeforeCreation(String field, Object invalid) throws Exception {
        var payload = validProduct();
        payload.put(field, invalid);
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(payload)))
                .andExpect(problem(400, "validation", URL))
                .andExpect(jsonPath("$.errors[*].field", hasItem(field)));
        verifyNoInteractions(products);
    }

    @Test
    void malformedJsonHasItsOwnProblemType() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(problem(400, "invalid-body", URL));
        verifyNoInteractions(products);
    }

    @Test
    void updateUsesTheIdFromThePath() throws Exception {
        when(products.update(any())).thenAnswer(returnsFirstArg());
        mvc.perform(put(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(validProduct())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Comet Ribbon"));
    }

    @Test
    void updateAlsoValidatesRequiredFields() throws Exception {
        var payload = validProduct();
        payload.remove("price");
        mvc.perform(put(URL + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(payload)))
                .andExpect(problem(400, "validation", URL + "/" + id))
                .andExpect(jsonPath("$.errors[*].field", hasItem("price")));
        verifyNoInteractions(products);
    }

    @Test
    void listMapsTheRequestedPageWithoutLosingItsTotal() throws Exception {
        Product item = new Product(id, "Galaxy milk", Category.FOOD, new BigDecimal("6.25"), "dairy@space.example");
        when(products.list(2, 1)).thenReturn(new Page<>(List.of(item), 2, 1, 7));
        mvc.perform(get(URL).param("page", "2").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.size").value(1)).andExpect(jsonPath("$.totalElements").value(7))
                .andExpect(jsonPath("$.content[0].id").value(id.toString()));
    }

    @ParameterizedTest
    @CsvSource({"page,-1", "size,0", "size,101"})
    void invalidPageParameterIsNamed(String field, String value) throws Exception {
        mvc.perform(get(URL).param(field, value))
                .andExpect(problem(400, "validation", URL))
                .andExpect(jsonPath("$.errors[*].field", hasItem(field)));
        verifyNoInteractions(products);
    }

    @Test
    void shortUuidIsRejectedBeforeLookup() throws Exception {
        String path = URL + "/0-0-4000-8000-1";
        mvc.perform(get(path)).andExpect(problem(400, "http-400", path));
        verifyNoInteractions(products);
    }

    @Test
    void missingProductReturnsNotFoundProblem() throws Exception {
        when(products.find(id)).thenThrow(new ProductNotFoundException(id));
        mvc.perform(get(URL + "/{id}", id)).andExpect(problem(404, "product-not-found", URL + "/" + id));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(products).delete(id);
    }

    @Test
    void unavailableExchangeReturnsServiceUnavailable() throws Exception {
        when(pricing.quote(id)).thenThrow(new ExchangeUnavailableException());
        String path = URL + "/" + id + "/lunar-price";
        mvc.perform(get(path)).andExpect(problem(503, "exchange-unavailable", path));
    }

    @Test
    void lookupReturnsStoredProduct() throws Exception {
        Product milk = new Product(id, "Galaxy milk", Category.FOOD, new BigDecimal("3.25"), "dairy@space.example");
        when(products.find(id)).thenReturn(milk);
        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.price").value(3.25));
    }

    @Test
    void quoteReturnsLunarCreditsForRequestedProduct() throws Exception {
        when(pricing.quote(id)).thenReturn(new LunarPricing.Quote(id, new BigDecimal("7.65"), "LCR"));
        mvc.perform(get(URL + "/{id}/lunar-price", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(id.toString()))
                .andExpect(jsonPath("$.amount").value(7.65))
                .andExpect(jsonPath("$.currency").value("LCR"));
    }
}
