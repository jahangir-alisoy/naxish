package az.naxish.auth;

import az.naxish.common.config.AppProperties;
import az.naxish.security.AuthenticatedUser;
import lombok.Getter;
import org.springframework.stereotype.Component;

@Component
@Getter
public class GuestAccounts {

    private static final String EMAIL = "kamran.plus@naxish.test";

    private final boolean enabled;

    public GuestAccounts(AppProperties properties) {
        this.enabled = properties.demoMode();
    }

    public String email() {
        return EMAIL;
    }

    public boolean isGuest(AuthenticatedUser user) {
        return user != null && EMAIL.equals(user.email());
    }
}
