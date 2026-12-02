package market.cosmocats.web;

import java.util.UUID;
import market.cosmocats.domain.Product;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {
    @Mapping(target = "id", source = "id")
    Product toProduct(UUID id, ProductInput input);

    ProductDto toProductDto(Product product);
}
