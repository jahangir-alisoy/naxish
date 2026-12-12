package az.naxish.auth.dto;

import az.naxish.user.dto.CurrentUserDto;

public record SignInResponse(String nextStep, CurrentUserDto user) {
}
