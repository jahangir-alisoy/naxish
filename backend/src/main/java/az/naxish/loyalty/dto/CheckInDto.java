package az.naxish.loyalty.dto;

import java.util.List;

public record CheckInDto(boolean available, boolean checkedInToday, int streak, int position, List<Integer> schedule, Integer awarded) {
}
