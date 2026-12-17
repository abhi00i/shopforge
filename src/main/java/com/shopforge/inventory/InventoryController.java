package com.shopforge.inventory;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
@Tag(name = "Inventory")
public class InventoryController {
    private final InventoryService inventory;

    public record AdjustRequest(@Min(-100000) @Max(100000) int delta) {}

    @GetMapping("/{productId}")
    public Map<String, Object> get(@PathVariable UUID productId) {
        return Map.of("productId", productId, "quantity", inventory.available(productId));
    }

    @PatchMapping("/{productId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> adjust(@PathVariable UUID productId, @Valid @RequestBody AdjustRequest r) {
        return Map.of("productId", productId, "quantity", inventory.adjust(productId, r.delta()));
    }
}
