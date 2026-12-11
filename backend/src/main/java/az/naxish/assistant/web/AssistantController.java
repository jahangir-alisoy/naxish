package az.naxish.assistant.web;

import az.naxish.assistant.AssistantReplyDto;
import az.naxish.assistant.AssistantService;
import az.naxish.assistant.TicketDto;
import az.naxish.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AssistantController {

    private final AssistantService assistant;

    @PostMapping("/assistant/ask")
    public AssistantReplyDto ask(@AuthenticationPrincipal AuthenticatedUser user, @RequestBody @Valid Question request,
                                 HttpServletRequest http) {
        return assistant.ask(user, request.question(), http.getRemoteAddr(), LocaleContextHolder.getLocale());
    }

    @GetMapping("/assistant/suggestions")
    public List<String> suggestions() {
        return assistant.suggestions(LocaleContextHolder.getLocale());
    }

    @GetMapping("/me/support/tickets")
    public List<TicketDto> tickets(@AuthenticationPrincipal AuthenticatedUser user) {
        return assistant.tickets(user.userId());
    }

    public record Question(@NotBlank @Size(max = 500) String question) {
    }
}
