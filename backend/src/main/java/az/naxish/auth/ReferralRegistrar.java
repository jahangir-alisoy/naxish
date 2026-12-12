package az.naxish.auth;

import az.naxish.user.domain.User;

public interface ReferralRegistrar {

    void register(User referee, String referralCode);
}
