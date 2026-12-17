package com.shopforge.order;

import com.shopforge.common.PageResponse;
import com.shopforge.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Orders")
public class OrderController {
    private final OrderService orders;

    @Operation(summary = "Checkout the cart. Send a unique Idempotency-Key header; retries return the same order.")
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@AuthenticationPrincipal AuthUser u,
                                  @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return orders.checkout(u.id(), key);
    }

    @GetMapping("/orders")
    public PageResponse<OrderResponse> mine(@AuthenticationPrincipal AuthUser u,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return orders.listForUser(u.id(), page, size);
    }

    @GetMapping("/orders/{id}")
    public OrderResponse get(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        return orders.get(u.id(), id);
    }

    @PostMapping("/orders/{id}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id) {
        return orders.cancel(u.id(), id);
    }

    @GetMapping("/admin/orders")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<OrderResponse> all(@RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return orders.listAll(page, size);
    }
}
