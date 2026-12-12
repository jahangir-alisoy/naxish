package az.naxish.catalog.domain;

import az.naxish.common.domain.NewAwareEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "product_inventory")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class ProductInventory extends NewAwareEntity<UUID> {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "total_quantity", nullable = false)
    private int totalQuantity;

    @Column(name = "reserved_quantity", nullable = false)
    private int reservedQuantity;

    @Column(name = "sold_quantity", nullable = false)
    private int soldQuantity;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    public UUID getId() {
        return productId;
    }

    public int available() {
        return Math.max(0, totalQuantity - reservedQuantity - soldQuantity);
    }
}
