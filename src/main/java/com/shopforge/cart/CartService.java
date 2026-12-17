package com.shopforge.cart;

import com.shopforge.cart.CartDtos.*;
import com.shopforge.cart.CartRepository.CartLine;
import com.shopforge.common.ApiException;
import com.shopforge.product.Product;
import com.shopforge.product.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartService {
    private final CartRepository cart;
    private final ProductRepository products;

    @Transactional
    public CartResponse addItem(UUID userId, AddItemRequest r) {
        requireActive(r.productId());
        cart.addQuantity(userId, r.productId(), r.quantity());
        return view(userId);
    }

    @Transactional
    public CartResponse updateItem(UUID userId, UUID productId, UpdateItemRequest r) {
        if (cart.setQuantity(userId, productId, r.quantity()) == 0) throw ApiException.notFound("Item not in cart");
        return view(userId);
    }

    @Transactional
    public CartResponse removeItem(UUID userId, UUID productId) {
        cart.remove(userId, productId);
        return view(userId);
    }

    @Transactional
    public void clear(UUID userId) { cart.clear(userId); }

    @Transactional(readOnly = true)
    public CartResponse view(UUID userId) {
        List<CartLine> lines = cart.findByUser(userId);
        var byId = products.findAllById(lines.stream().map(CartLine::productId).toList()).stream()
                .collect(java.util.stream.Collectors.toMap(Product::getId, p -> p));
        List<CartItemView> items = lines.stream().map(l -> {
            Product p = byId.get(l.productId());
            BigDecimal line = p.getPrice().multiply(BigDecimal.valueOf(l.quantity()));
            return new CartItemView(p.getId(), p.getName(), p.getPrice(), l.quantity(), line);
        }).toList();
        BigDecimal total = items.stream().map(CartItemView::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items, total);
    }

    private void requireActive(UUID productId) {
        if (!products.findById(productId).map(Product::isActive).orElse(false)) {
            throw ApiException.notFound("Product not found");
        }
    }
}
