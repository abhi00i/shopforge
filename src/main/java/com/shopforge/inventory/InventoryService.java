package com.shopforge.inventory;

import com.shopforge.common.ApiException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventoryService {
    private final InventoryRepository repo;

    @Transactional
    public void initialise(UUID productId, int quantity) {
        repo.save(new Inventory(productId, quantity));
    }

    @Transactional(readOnly = true)
    public int available(UUID productId) {
        return repo.findById(productId).map(Inventory::getQuantity)
                .orElseThrow(() -> ApiException.notFound("Inventory not found"));
    }

    /** @return true if the units were reserved (stock decremented). */
    @Transactional
    public boolean tryReserve(UUID productId, int quantity) {
        return repo.tryDecrement(productId, quantity) == 1;
    }

    @Transactional
    public void release(UUID productId, int quantity) {
        repo.increment(productId, quantity);
    }

    /** Admin stock correction: positive adds stock, negative removes (never below zero). */
    @Transactional
    public int adjust(UUID productId, int delta) {
        if (delta == 0) throw ApiException.badRequest("delta must not be 0");
        if (delta > 0) {
            if (repo.increment(productId, delta) == 0) throw ApiException.notFound("Inventory not found");
        } else if (!tryReserve(productId, -delta)) {
            throw ApiException.conflict("Not enough stock to remove");
        }
        return available(productId);
    }
}
