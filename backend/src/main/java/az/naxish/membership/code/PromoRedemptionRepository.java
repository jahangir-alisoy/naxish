package az.naxish.membership.code;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PromoRedemptionRepository extends JpaRepository<PromoRedemption, UUID> {

    boolean existsByPromoCodeIdAndUserId(UUID promoCodeId, UUID userId);

    List<PromoRedemption> findByPromoCodeIdIn(Collection<UUID> promoCodeIds);
}
