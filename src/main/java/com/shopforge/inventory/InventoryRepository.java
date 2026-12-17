package com.shopforge.inventory;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, UUID> {

    /**
     * Atomic "check and decrement" in ONE SQL statement. Under concurrency Postgres row-locks the row,
     * so two buyers can never both take the last unit. Returns 0 rows if stock is insufficient.
     */
    @Modifying
    @Query("update Inventory i set i.quantity = i.quantity - :qty where i.productId = :pid and i.quantity >= :qty")
    int tryDecrement(@Param("pid") UUID productId, @Param("qty") int qty);

    @Modifying
    @Query("update Inventory i set i.quantity = i.quantity + :qty where i.productId = :pid")
    int increment(@Param("pid") UUID productId, @Param("qty") int qty);
}
