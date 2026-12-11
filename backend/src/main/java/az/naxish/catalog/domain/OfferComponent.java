package az.naxish.catalog.domain;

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

@Entity
@Table(name = "offer_components")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class OfferComponent extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offer_id")
    private Offer offer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private PartnerProduct product;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "negotiated_unit_cost")
    private BigDecimal negotiatedUnitCost;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    OfferComponent(Offer offer, PartnerProduct product, int quantity, BigDecimal negotiatedUnitCost, int sortOrder) {
        this.offer = offer;
        this.product = product;
        this.quantity = quantity;
        this.negotiatedUnitCost = negotiatedUnitCost;
        this.sortOrder = sortOrder;
    }
}
