package az.naxish.assistant;

import java.util.List;

public record AssistantReplyDto(boolean answered, String answer, String link, String matched, int confidence, List<String> related,
                                Long ticketNumber, boolean signInRequired) {
}
