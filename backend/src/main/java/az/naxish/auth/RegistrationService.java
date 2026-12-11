package az.naxish.auth;

import az.naxish.audit.AuditService;
import az.naxish.auth.dto.RegisterRequest;
import az.naxish.auth.dto.SignInResponse;
import az.naxish.common.crypto.IpHasher;
import az.naxish.common.crypto.SecureCodes;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.error.RateLimitedException;
import az.naxish.security.RateLimitDecision;
import az.naxish.security.RateLimiter;
import az.naxish.user.UserAccountService;
import az.naxish.user.domain.EmailAddresses;
import az.naxish.user.domain.User;
import az.naxish.user.domain.UserPreferences;
import az.naxish.user.domain.UserPreferencesRepository;
import az.naxish.user.domain.UserRepository;
import az.naxish.user.domain.Usernames;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository users;
    private final UserPreferencesRepository preferences;
    private final SessionService sessions;
    private final UserAccountService accounts;
    private final ObjectProvider<ReferralRegistrar> referrals;
    private final RateLimiter rateLimiter;
    private final IpHasher ipHasher;
    private final AuditService audit;
    private final Clock clock;

    @Transactional
    public SignInService.SignInResult register(RegisterRequest request, String userAgent, String ip, Locale locale) {
        RateLimitDecision decision = rateLimiter.tryAcquire("register-ip:" + ip, 10, Duration.ofHours(1));
        if (!decision.allowed()) {
            throw new RateLimitedException(ErrorCode.RATE_LIMITED, decision.retryAfter());
        }
        String email = EmailAddresses.normalize(request.email());
        if (!EmailAddresses.isValid(email)) {
            throw ApiException.field(ErrorCode.VALIDATION_FAILED, "email");
        }
        if (users.findByEmail(email).isPresent()) {
            throw ApiException.field(ErrorCode.EMAIL_ALREADY_REGISTERED, "email");
        }
        String username = Usernames.normalize(request.username());
        if (!Usernames.isAllowed(username)) {
            throw ApiException.field(ErrorCode.VALIDATION_FAILED, "username");
        }
        if (users.existsByUsername(username)) {
            throw ApiException.field(ErrorCode.USERNAME_TAKEN, "username");
        }
        Instant now = clock.instant();
        User user = User.registerUnverified(email, referralCode(), ipHasher.hash(ip), request.firstName().trim(),
                request.lastName().trim(), username, now);
        users.save(user);
        preferences.save(UserPreferences.defaults(user.getId(), locale.getLanguage(), now));
        if (request.referralCode() != null && !request.referralCode().isBlank()) {
            ReferralRegistrar registrar = referrals.getIfAvailable();
            if (registrar != null) {
                registrar.register(user, request.referralCode().trim().toUpperCase(Locale.ROOT));
            }
        }
        audit.user(user.getId(), "REGISTERED", Map.of("verified", false));
        SessionService.IssuedSession session = sessions.open(user, userAgent, ip);
        return new SignInService.SignInResult(session.token(), new SignInResponse("DONE", accounts.currentUser(user.getId())));
    }

    private String referralCode() {
        String code = SecureCodes.crockford(8);
        while (users.existsByReferralCode(code)) {
            code = SecureCodes.crockford(8);
        }
        return code;
    }
}
