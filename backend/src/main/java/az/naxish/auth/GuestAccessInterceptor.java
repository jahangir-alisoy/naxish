package az.naxish.auth;

import az.naxish.common.error.ApiException;
import az.naxish.common.error.ErrorCode;
import az.naxish.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class GuestAccessInterceptor implements HandlerInterceptor {

    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final List<String> OPEN_PREFIXES = List.of("/api/v1/me/favorites", "/api/v1/me/check-in", "/api/v1/me/notifications");

    private final GuestAccounts guests;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (READ_METHODS.contains(request.getMethod()) || !guests.isGuest(currentUser())) {
            return true;
        }
        String path = request.getRequestURI();
        if (isRestricted(path)) {
            throw ApiException.of(ErrorCode.GUEST_READ_ONLY);
        }
        return true;
    }

    private static boolean isRestricted(String path) {
        boolean ownAccount = (path.equals("/api/v1/me") || path.startsWith("/api/v1/me/")) && OPEN_PREFIXES.stream().noneMatch(path::startsWith);
        return ownAccount || path.equals("/api/v1/auth/logout-all");
    }

    private static AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user ? user : null;
    }
}
