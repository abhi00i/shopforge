package com.shopforge.product;

import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

public final class ProductDtos {
    private ProductDtos() {}

    public record ProductRequest(@NotBlank @Size(max = 64) String sku,
                                 @NotBlank @Size(max = 200) String name,
                                 @Size(max = 2000) String description,
                                 @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
                                 @Min(0) Integer initialStock) {}

    public record ProductUpdateRequest(@NotBlank @Size(max = 200) String name,
                                       @Size(max = 2000) String description,
                                       @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
                                       boolean active) {}

    /** Serializable because it is stored in the Redis cache. */
    public record ProductResponse(UUID id, String sku, String name, String description,
                                  BigDecimal price, boolean active) implements Serializable {
        public static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getPrice(), p.isActive());
        }
    }
}
