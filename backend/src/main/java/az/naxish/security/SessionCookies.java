package az.naxish.security;

import az.naxish.common.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import java.time.Duration;
import java.util.Optional;

@Component
public class SessionCookies {

    private final AppProperties.Session settings;
    private final CsrfTokenRepository csrfTokens;

    public SessionCookies(AppProperties properties, CsrfTokenRepository csrfTokens) {
        this.settings = properties.session();
        this.csrfTokens = csrfTokens;
    }

    public Optional<String> read(HttpServletRequest request) {
        return Optional.ofNullable(WebUtils.getCookie(request, settings.cookieName()))
                .map(jakarta.servlet.http.Cookie::getValue)
                .filter(value -> !value.isBlank());
    }

    public void write(HttpServletRequest request, HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, base(token).maxAge(settings.absoluteTimeout()).build().toString());
        rotateCsrf(request, response);
    }

    public void clear(HttpServletRequest request, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, base("").maxAge(Duration.ZERO).build().toString());
        rotateCsrf(request, response);
    }

    private void rotateCsrf(HttpServletRequest request, HttpServletResponse response) {
        CsrfToken token = csrfTokens.generateToken(request);
        csrfTokens.saveToken(token, request, response);
        response.setHeader(token.getHeaderName(), token.getToken());
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(settings.cookieName(), value)
                .httpOnly(true)
                .secure(settings.cookieSecure())
                .sameSite(settings.cookieSameSite())
                .path("/");
    }
}
