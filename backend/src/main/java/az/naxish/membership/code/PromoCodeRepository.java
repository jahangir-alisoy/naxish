package az.naxish.membership.code;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PromoCodeRepository extends JpaRepository<PromoCode, UUID> {

    Optional<PromoCode> findByCodeKey(String codeKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PromoCode p where p.id = :id")
    Optional<PromoCode> findForUpdate(@Param("id") UUID id);

    boolean existsByCodeKey(String codeKey);

    Optional<PromoCode> findByProviderReference(String providerReference);

    List<PromoCode> findByOwnerUserIdAndSourceOrderByCreatedAtDesc(UUID ownerUserId, PromoSource source);
}
