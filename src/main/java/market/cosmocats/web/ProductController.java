package market.cosmocats.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import market.cosmocats.catalog.Page;
import market.cosmocats.catalog.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService products;
    private final ProductMapper productMapper;

    public ProductController(ProductService products, ProductMapper productMapper) {
        this.products = products;
        this.productMapper = productMapper;
    }

    @GetMapping
    public Page<ProductDto> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                 @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return products.list(page, size).map(productMapper::toProductDto);
    }

    @GetMapping("/{id}")
    public ProductDto get(@PathVariable UUID id) {
        return productMapper.toProductDto(products.find(id));
    }

    @PostMapping
    public ResponseEntity<ProductDto> create(@Valid @RequestBody ProductInput input) {
        var product = products.create(productMapper.toProduct(UUID.randomUUID(), input));
        return ResponseEntity.created(URI.create("/api/products/" + product.id())).body(productMapper.toProductDto(product));
    }

    @PutMapping("/{id}")
    public ProductDto update(@PathVariable UUID id, @Valid @RequestBody ProductInput input) {
        return productMapper.toProductDto(products.update(productMapper.toProduct(id, input)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        products.delete(id);
        return ResponseEntity.noContent().build();
    }
}
