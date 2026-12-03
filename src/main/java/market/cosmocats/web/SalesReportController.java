package market.cosmocats.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.List;
import market.cosmocats.storage.Orders;
import market.cosmocats.catalog.ProductSales;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SalesReportController {
    private final Orders orders;

    public SalesReportController(Orders orders) {
        this.orders = orders;
    }

    @GetMapping("/api/reports/top-products")
    public List<ProductSales> topProducts(@RequestParam Instant since,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return orders.topProductsSince(since, PageRequest.of(0, limit));
    }
}
