package com.shopforge.cart;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class CartDtos {
    private CartDtos() {}

    public record AddItemRequest(@NotNull UUID productId, @Min(1) @Max(100) int quantity) {}

    public record UpdateItemRequest(@Min(1) @Max(100) int quantity) {}

    public record CartItemView(UUID productId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}

    public record CartResponse(List<CartItemView> items, BigDecimal total) {}
}
