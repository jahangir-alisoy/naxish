package az.naxish.cart;

import az.naxish.common.domain.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cart_items")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class CartItem extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id")
    private Cart cart;

    @Column(name = "offer_id", nullable = false)
    private UUID offerId;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price_at_add", nullable = false)
    private BigDecimal unitPriceAtAdd;

    @Column(name = "recommendation_request_id")
    private String recommendationRequestId;

    @Column(name = "added_at", nullable = false)
    private Instant addedAt;

    CartItem(Cart cart, UUID offerId, int quantity, BigDecimal unitPriceAtAdd, String recommendationRequestId, Instant addedAt) {
        this.cart = cart;
        this.offerId = offerId;
        this.quantity = quantity;
        this.unitPriceAtAdd = unitPriceAtAdd;
        this.recommendationRequestId = recommendationRequestId;
        this.addedAt = addedAt;
    }

    public void changeQuantity(int quantity) {
        this.quantity = quantity;
    }

    public void refreshPrice(BigDecimal unitPrice) {
        this.unitPriceAtAdd = unitPrice;
    }
}
