package az.naxish.security;

import az.naxish.user.domain.UserStatus;

import java.util.UUID;

public record AuthenticatedUser(UUID userId, UUID sessionId, String email, boolean emailVerified, UserStatus status) {
}
