package az.naxish.auth;

import az.naxish.audit.AuditService;
import az.naxish.auth.dto.SignInResponse;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.error.RateLimitedException;
import az.naxish.security.RateLimitDecision;
import az.naxish.security.RateLimiter;
import az.naxish.user.UserAccountService;
import az.naxish.user.domain.User;
import az.naxish.user.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GuestSignInService {

    private final GuestAccounts guests;
    private final UserRepository users;
    private final SessionService sessions;
    private final UserAccountService accounts;
    private final RateLimiter rateLimiter;
    private final AuditService audit;

    @Transactional
    public SignInService.SignInResult signIn(String userAgent, String ip) {
        if (!guests.enabled()) {
            throw ApiException.notFound();
        }
        RateLimitDecision decision = rateLimiter.tryAcquire("guest-ip:" + ip, 30, Duration.ofHours(1));
        if (!decision.allowed()) {
            throw new RateLimitedException(ErrorCode.RATE_LIMITED, decision.retryAfter());
        }
        User user = users.findByEmail(guests.email()).filter(User::isActive).orElseThrow(ApiException::notFound);
        SessionService.IssuedSession session = sessions.open(user, userAgent, ip);
        audit.user(user.getId(), "GUEST_SIGNED_IN", Map.of());
        return new SignInService.SignInResult(session.token(), new SignInResponse("DONE", accounts.currentUser(user.getId())));
    }
}
