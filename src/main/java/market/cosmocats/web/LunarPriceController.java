package market.cosmocats.web;

import java.util.UUID;
import market.cosmocats.exchange.LunarPricing;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class LunarPriceController {
    private final LunarPricing pricing;

    public LunarPriceController(LunarPricing pricing) {
        this.pricing = pricing;
    }

    @GetMapping("/{id}/lunar-price")
    public LunarPricing.Quote quote(@PathVariable UUID id) {
        return pricing.quote(id);
    }
}
