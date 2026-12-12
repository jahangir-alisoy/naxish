package az.naxish.auth;

import az.naxish.audit.AuditService;
import az.naxish.auth.domain.OtpChallenge;
import az.naxish.auth.domain.OtpChallengeRepository;
import az.naxish.auth.domain.OtpPurpose;
import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.common.error.RateLimitedException;
import az.naxish.notification.EmailSender;
import az.naxish.notification.EmailTemplateRenderer;
import az.naxish.security.AuthenticatedUser;
import az.naxish.user.UserAccountService;
import az.naxish.user.domain.EmailAddresses;
import az.naxish.user.domain.User;
import az.naxish.user.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmailChangeService {

    private final OtpService otpService;
    private final OtpChallengeRepository challenges;
    private final UserRepository users;
    private final UserAccountService accounts;
    private final SessionService sessions;
    private final EmailSender emailSender;
    private final EmailTemplateRenderer templates;
    private final AuditService audit;
    private final Clock clock;

    @Transactional(noRollbackFor = {ApiException.class, RateLimitedException.class})
    public long request(AuthenticatedUser principal, String rawEmail, String ip, Locale locale) {
        String email = EmailAddresses.normalize(rawEmail);
        if (!EmailAddresses.isValid(email)) {
            throw ApiException.field(ErrorCode.VALIDATION_FAILED, "newEmail");
        }
        User user = accounts.require(principal.userId());
        if (email.equals(user.email())) {
            throw ApiException.field(ErrorCode.VALIDATION_FAILED, "newEmail");
        }
        long resendAfter = otpService.request(email, OtpPurpose.EMAIL_CHANGE, user.getId(), ip, locale);
        audit.user(user.getId(), "EMAIL_CHANGE_REQUESTED", Map.of("newEmail", EmailAddresses.mask(email)));
        return resendAfter;
    }

    @Transactional(noRollbackFor = {ApiException.class, RateLimitedException.class})
    public SessionService.IssuedSession confirm(AuthenticatedUser principal, String code, String userAgent, String ip, Locale locale) {
        User user = accounts.require(principal.userId());
        OtpChallenge latest = challenges.findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), OtpPurpose.EMAIL_CHANGE)
                .orElseThrow(() -> ApiException.of(ErrorCode.OTP_INVALID));
        OtpChallenge verified = otpService.verify(latest.email(), OtpPurpose.EMAIL_CHANGE, user.getId(), code, ip);
        String newEmail = verified.email();
        if (users.existsByEmail(newEmail)) {
            throw ApiException.of(ErrorCode.EMAIL_UNAVAILABLE);
        }
        String previousEmail = user.email();
        user.changeEmail(newEmail, clock.instant());
        users.flush();
        sessions.revokeAll(user.getId(), "EMAIL_CHANGED");
        SessionService.IssuedSession session = sessions.open(user, userAgent, ip);
        emailSender.send(templates.emailChangedNotice(previousEmail, EmailAddresses.mask(newEmail), locale));
        audit.user(user.getId(), "EMAIL_CHANGED", Map.of("from", EmailAddresses.mask(previousEmail), "to", EmailAddresses.mask(newEmail)));
        return session;
    }
}
