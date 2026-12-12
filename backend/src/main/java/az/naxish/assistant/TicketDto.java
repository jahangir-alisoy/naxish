package az.naxish.assistant;

import java.time.Instant;

public record TicketDto(long number, String question, String status, Instant createdAt) {
}
