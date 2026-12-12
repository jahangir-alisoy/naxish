package az.naxish.auth.dto;

import az.naxish.user.dto.CurrentUserDto;

public record SessionResponse(boolean authenticated, CurrentUserDto user) {
}
