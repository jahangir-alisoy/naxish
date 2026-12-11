package az.naxish.catalog.domain;

import az.naxish.common.domain.AbstractEntity;
import az.naxish.common.i18n.LocalizedText;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "offers")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class Offer extends AbstractEntity {

    @Column(nullable = false)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(name = "offer_type", nullable = false)
    private OfferType offerType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "primary_category_id")
    private Category primaryCategory;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText title;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText subtitle;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private LocalizedText description;

    @Column(name = "image_path")
    private String imagePath;

    @Column(name = "selling_price", nullable = false)
    private BigDecimal sellingPrice;

    @Column(nullable = false)
    private String currency = "AZN";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfferVisibility visibility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfferStatus status;

    @Column(name = "sale_starts_at", nullable = false)
    private Instant saleStartsAt;

    @Column(name = "sale_ends_at", nullable = false)
    private Instant saleEndsAt;

    @Column(name = "max_per_order", nullable = false)
    private int maxPerOrder;

    @Column(name = "business_priority", nullable = false)
    private int businessPriority;

    @Column(nullable = false)
    private boolean featured;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<String> tags = new ArrayList<>();

    @Column(name = "search_key", nullable = false)
    private String searchKey = "";

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    @OneToMany(mappedBy = "offer", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<OfferComponent> components = new ArrayList<>();

    public void shiftSaleWindow(Duration shift, Instant now) {
        this.saleStartsAt = saleStartsAt.plus(shift);
        this.saleEndsAt = saleEndsAt.plus(shift);
        this.updatedAt = now;
    }

    public void restartSale(Instant startsAt, Instant now) {
        this.saleStartsAt = startsAt;
        this.updatedAt = now;
    }

    public boolean isOnSaleAt(Instant now) {
        return status == OfferStatus.PUBLISHED && !now.isBefore(saleStartsAt) && now.isBefore(saleEndsAt);
    }

    public List<UUID> categoryIds() {
        List<UUID> ids = new ArrayList<>();
        ids.add(primaryCategory.getId());
        components.forEach(component -> {
            if (!ids.contains(component.product().category().getId())) {
                ids.add(component.product().category().getId());
            }
        });
        return ids;
    }

    public List<String> tags() {
        return List.copyOf(tags);
    }

    public List<OfferComponent> components() {
        return List.copyOf(components);
    }
}
