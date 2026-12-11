package az.naxish.loyalty.dto;

public record AchievementDto(String code, long progress, long target, boolean unlocked) {
}
