package az.naxish.recommendation.web;

import az.naxish.catalog.ViewerResolver;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.error.RateLimitedException;
import az.naxish.recommendation.InteractionService;
import az.naxish.recommendation.InterestProfileService;
import az.naxish.recommendation.Placement;
import az.naxish.recommendation.RecommendationService;
import az.naxish.recommendation.domain.InteractionType;
import az.naxish.recommendation.dto.InteractionBatch;
import az.naxish.recommendation.dto.RecommendationsDto;
import az.naxish.security.AuthenticatedUser;
import az.naxish.security.RateLimitDecision;
import az.naxish.security.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendations;
    private final InteractionService interactions;
    private final InterestProfileService profiles;
    private final ViewerResolver viewers;
    private final RateLimiter rateLimiter;

    @GetMapping("/recommendations")
    public RecommendationsDto recommendations(@AuthenticationPrincipal AuthenticatedUser user,
                                              @RequestParam(defaultValue = "HOME") Placement placement,
                                              @RequestParam(required = false) UUID offerId,
                                              @RequestParam(defaultValue = "12") @Min(1) @Max(24) int limit) {
        return recommendations.recommend(viewers.resolve(user), placement, offerId, limit);
    }

    @PostMapping("/interactions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void interactions(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody InteractionBatch batch,
                             HttpServletRequest request) {
        String key = user == null ? "interactions-ip:" + request.getRemoteAddr() : "interactions-user:" + user.userId();
        RateLimitDecision decision = rateLimiter.tryAcquire(key, 120, Duration.ofMinutes(1));
        if (!decision.allowed()) {
            throw new RateLimitedException(ErrorCode.RATE_LIMITED, decision.retryAfter());
        }
        UUID userId = user == null ? null : user.userId();
        batch.events().forEach(event -> interactions.record(userId, InteractionType.valueOf(event.type().name()), event.offerId(),
                event.categoryId(), event.query(), event.requestId(), event.placement()));
    }

    @DeleteMapping("/me/personalization-data")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@AuthenticationPrincipal AuthenticatedUser user) {
        profiles.reset(user.userId());
    }
}
