package com.shopforge.order;

import com.shopforge.cart.CartRepository;
import com.shopforge.cart.CartRepository.CartLine;
import com.shopforge.common.ApiException;
import com.shopforge.common.Idempotency;
import com.shopforge.common.PageResponse;
import com.shopforge.inventory.InventoryService;
import com.shopforge.messaging.OrderEvent;
import com.shopforge.product.Product;
import com.shopforge.product.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orders;
    private final CartRepository cart;
    private final ProductRepository products;
    private final InventoryService inventory;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate tx;
    private final JdbcTemplate jdbc;

    /**
     * Cart -> order, all-or-nothing, safe to retry:
     *  1. advisory lock on (user, idempotency key) so duplicate/concurrent requests run one at a time
     *  2. if an order with this key exists, return it (idempotent replay)
     *  3. atomically reserve stock for each line; any failure rolls back EVERYTHING
     *  4. create the order, clear the cart, publish "order.created" after commit
     */
    public OrderResponse checkout(UUID userId, String rawKey) {
        String key = Idempotency.requireKey(rawKey);
        return tx.execute(status -> doCheckout(userId, key));
    }

    private OrderResponse doCheckout(UUID userId, String key) {
        jdbc.queryForObject("select pg_advisory_xact_lock(hashtext(?))::text", String.class, userId + ":" + key);

        var existing = orders.findByUserIdAndIdempotencyKey(userId, key);
        if (existing.isPresent()) return OrderResponse.from(existing.get());

        List<CartLine> lines = cart.findByUser(userId);
        if (lines.isEmpty()) throw ApiException.badRequest("Cart is empty");

        Map<UUID, Product> byId = products.findAllById(lines.stream().map(CartLine::productId).toList()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        PurchaseOrder order = new PurchaseOrder();
        order.setUserId(userId);
        order.setStatus(OrderStatus.PENDING);
        order.setIdempotencyKey(key);

        BigDecimal total = BigDecimal.ZERO;
        for (CartLine line : lines) { // already sorted by product id -> consistent lock order, no deadlocks
            Product p = byId.get(line.productId());
            if (p == null || !p.isActive()) throw ApiException.conflict("A product in your cart is no longer available");
            if (!inventory.tryReserve(p.getId(), line.quantity())) {
                throw ApiException.conflict("Insufficient stock for " + p.getSku());
            }
            OrderItem item = new OrderItem();
            item.setProductId(p.getId());
            item.setProductName(p.getName());   // price/name snapshot: later edits don't change history
            item.setUnitPrice(p.getPrice());
            item.setQuantity(line.quantity());
            order.addItem(item);
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
        }
        order.setTotal(total);
        orders.saveAndFlush(order); // flush so generated id/createdAt are populated for the response
        cart.clear(userId);
        events.publishEvent(OrderEvent.of("order.created", order));
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancel(UUID userId, UUID orderId) {
        PurchaseOrder o = orders.findByIdForUpdate(orderId)
                .filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Order not found"));
        if (o.getStatus() != OrderStatus.PENDING) {
            throw ApiException.conflict("Only PENDING orders can be cancelled (status: " + o.getStatus() + ")");
        }
        cancelLocked(o);
        return OrderResponse.from(o);
    }

    /** Called by the scheduler for unpaid orders. Locks the row and re-checks status, so it is race-safe vs payment. */
    @Transactional
    public void expire(UUID orderId) {
        orders.findByIdForUpdate(orderId)
                .filter(o -> o.getStatus() == OrderStatus.PENDING)
                .ifPresent(this::cancelLocked);
    }

    private void cancelLocked(PurchaseOrder o) {
        o.getItems().forEach(i -> inventory.release(i.getProductId(), i.getQuantity()));
        o.setStatus(OrderStatus.CANCELLED);
        events.publishEvent(OrderEvent.of("order.cancelled", o));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID userId, UUID orderId) {
        return orders.findById(orderId).filter(o -> o.getUserId().equals(userId))
                .map(OrderResponse::from)
                .orElseThrow(() -> ApiException.notFound("Order not found"));
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listForUser(UUID userId, int page, int size) {
        Page<PurchaseOrder> p = orders.findByUserId(userId, pageable(page, size));
        return PageResponse.of(p, OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> listAll(int page, int size) {
        return PageResponse.of(orders.findAll(pageable(page, size)), OrderResponse::from);
    }

    private static PageRequest pageable(int page, int size) {
        return PageRequest.of(Math.max(page, 0), PageResponse.clampSize(size), Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
