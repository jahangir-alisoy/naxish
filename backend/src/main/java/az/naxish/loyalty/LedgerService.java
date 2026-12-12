package az.naxish.loyalty;

import az.naxish.loyalty.domain.LedgerEntry;
import az.naxish.loyalty.domain.LedgerEntryRepository;
import az.naxish.loyalty.domain.LedgerEntryType;
import az.naxish.loyalty.domain.LedgerSourceType;
import az.naxish.loyalty.domain.LoyaltyAccount;
import az.naxish.loyalty.domain.LoyaltyAccountRepository;
import az.naxish.loyalty.domain.LoyaltyTier;
import az.naxish.loyalty.domain.LoyaltyTierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerService {

    private final LedgerEntryRepository entries;
    private final LoyaltyAccountRepository accounts;
    private final LoyaltyTierRepository tiers;
    private final Clock clock;

    @Transactional(propagation = Propagation.REQUIRED)
    public LoyaltyAccount lockAccount(UUID userId) {
        String baseTier = tiers.findAllByOrderByThresholdPointsAsc().getFirst().code();
        accounts.insertIfAbsent(userId, baseTier, clock.instant());
        return accounts.findForUpdate(userId).orElseThrow();
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public Optional<LedgerEntry> post(PostingRequest request) {
        if (request.points() == 0) {
            return Optional.empty();
        }
        LoyaltyAccount account = lockAccount(request.userId());
        if (entries.findByIdempotencyKey(request.idempotencyKey()).isPresent()) {
            return Optional.empty();
        }
        LedgerEntryType reversedType = null;
        if (request.reversesEntryId() != null) {
            reversedType = entries.findById(request.reversesEntryId()).map(LedgerEntry::entryType).orElse(null);
        }
        Instant now = clock.instant();
        LedgerEntry entry = entries.save(new LedgerEntry(request.userId(), request.type(), request.points(), request.idempotencyKey(),
                request.sourceType(), request.sourceId(), request.reversesEntryId(), request.descriptionKey(), request.params(), now));
        account.apply(request.type(), request.points(), reversedType, now);
        account.assignTier(tierFor(account.tierQualifyingPoints()).code());
        return Optional.of(entry);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public Optional<LedgerEntry> reverse(String originalKey, String descriptionKey) {
        return entries.findByIdempotencyKey(originalKey)
                .flatMap(original -> post(new PostingRequest(original.userId(), LedgerEntryType.REVERSAL, -original.points(),
                        "REVERSAL:" + original.getId(), original.sourceType(), original.sourceId(), original.getId(), descriptionKey,
                        original.descriptionParams())));
    }

    @Transactional(readOnly = true)
    public Optional<LedgerEntry> find(String idempotencyKey) {
        return entries.findByIdempotencyKey(idempotencyKey);
    }

    public LoyaltyTier tierFor(long qualifyingPoints) {
        List<LoyaltyTier> ordered = tiers.findAllByOrderByThresholdPointsAsc();
        LoyaltyTier current = ordered.getFirst();
        for (LoyaltyTier tier : ordered) {
            if (qualifyingPoints >= tier.thresholdPoints()) {
                current = tier;
            }
        }
        return current;
    }

    public record PostingRequest(UUID userId, LedgerEntryType type, long points, String idempotencyKey, LedgerSourceType sourceType,
                                 UUID sourceId, UUID reversesEntryId, String descriptionKey, Map<String, String> params) {
    }
}
