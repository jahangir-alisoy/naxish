package az.naxish.catalog.domain;

import az.naxish.common.domain.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_movements")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InventoryMovement extends AbstractEntity {

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false)
    private MovementType movementType;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "order_id")
    private UUID orderId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public InventoryMovement(UUID productId, MovementType movementType, int quantity, UUID orderId, Instant createdAt) {
        this.productId = productId;
        this.movementType = movementType;
        this.quantity = quantity;
        this.orderId = orderId;
        this.createdAt = createdAt;
    }
}
