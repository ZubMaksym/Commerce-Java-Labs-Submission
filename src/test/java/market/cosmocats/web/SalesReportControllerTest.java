package market.cosmocats.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import market.cosmocats.storage.Orders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import market.cosmocats.catalog.ProductSales;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SalesReportController.class)
class SalesReportControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean Orders orders;

    @Test
    void reportExposesOnlyTheProjectedFields() throws Exception {
        Instant since = Instant.parse("2026-01-10T00:00:00Z");
        UUID id = UUID.randomUUID();
        var sales = new ProductSales(id, "Comet ribbon", 4);
        when(orders.topProductsSince(since, PageRequest.of(0, 10))).thenReturn(List.of(sales));

        mvc.perform(get("/api/reports/top-products").param("since", since.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value(id.toString()))
                .andExpect(jsonPath("$[0].name").value("Comet ribbon"))
                .andExpect(jsonPath("$[0].unitsSold").value(4))
                .andExpect(jsonPath("$[0].price").doesNotExist());
    }

    @Test
    void rejectsUnboundedReports() throws Exception {
        mvc.perform(get("/api/reports/top-products").param("since", Instant.EPOCH.toString()).param("limit", "101"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(orders);
    }
}
