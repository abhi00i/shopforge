package com.shopforge.cart;

import com.shopforge.cart.CartDtos.*;
import com.shopforge.security.AuthUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Tag(name = "Cart")
public class CartController {
    private final CartService cart;

    @GetMapping
    public CartResponse get(@AuthenticationPrincipal AuthUser u) { return cart.view(u.id()); }

    @PostMapping("/items")
    public CartResponse add(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody AddItemRequest r) {
        return cart.addItem(u.id(), r);
    }

    @PutMapping("/items/{productId}")
    public CartResponse update(@AuthenticationPrincipal AuthUser u, @PathVariable UUID productId,
                               @Valid @RequestBody UpdateItemRequest r) {
        return cart.updateItem(u.id(), productId, r);
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse remove(@AuthenticationPrincipal AuthUser u, @PathVariable UUID productId) {
        return cart.removeItem(u.id(), productId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clear(@AuthenticationPrincipal AuthUser u) { cart.clear(u.id()); }
}
