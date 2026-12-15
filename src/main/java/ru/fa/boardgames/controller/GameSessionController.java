package ru.fa.boardgames.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.fa.boardgames.config.SecurityUser;
import ru.fa.boardgames.dto.GameSessionDto;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.service.BoardGameService;
import ru.fa.boardgames.service.GameSessionService;

import java.util.List;

/**
 * Контроллер игровых сессий.
 *
 * Реализует:
 *   - просмотр открытых сессий и своих записей;
 *   - создание сессии администратором (в клубе или онлайн в Discord);
 *   - запись игрока и отмену записи;
 *   - отмену и удаление сессии администратором.
 */
@Controller
@RequestMapping("/sessions")
public class GameSessionController {

    private final GameSessionService sessionService;
    private final BoardGameService boardGameService;

    public GameSessionController(GameSessionService sessionService,
                                 BoardGameService boardGameService) {
        this.sessionService = sessionService;
        this.boardGameService = boardGameService;
    }

    /**
     * Страница сессий: открытые сессии карточками и таблица записей.
     */
    @GetMapping
    public String listSessions(@AuthenticationPrincipal SecurityUser currentUser,
                               Model model) {
        boolean isAdmin = currentUser != null && currentUser.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        List<GameSession> openSessions = sessionService.findOpen();
        model.addAttribute("openSessions", openSessions);
        model.addAttribute("mySessions", isAdmin
                ? sessionService.findAllSorted()
                : sessionService.findByParticipant(currentUser.getId()));
        model.addAttribute("allMode", isAdmin);
        model.addAttribute("hasGames", !boardGameService.findAvailable().isEmpty());
        return "sessions/list";
    }

    /**
     * Форма создания сессии (только ADMIN).
     */
    @GetMapping("/new")
    public String newSessionForm(Model model) {
        model.addAttribute("sessionDto", new GameSessionDto());
        model.addAttribute("games", boardGameService.findAvailable());
        return "sessions/form";
    }

    /**
     * Создание сессии (только ADMIN).
     */
    @PostMapping("/create")
    public String createSession(@AuthenticationPrincipal SecurityUser currentUser,
                                @Valid @ModelAttribute("sessionDto") GameSessionDto dto,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("games", boardGameService.findAvailable());
            return "sessions/form";
        }
        try {
            sessionService.create(dto, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Сессия создана. Запись открыта");
            return "redirect:/sessions";
        } catch (Exception e) {
            model.addAttribute("games", boardGameService.findAvailable());
            model.addAttribute("errorMessage", e.getMessage());
            return "sessions/form";
        }
    }

    /**
     * Запись текущего игрока на сессию.
     *
     * @param from откуда пришёл запрос: "games" - вернуться в каталог,
     *             иначе - на страницу сессий
     */
    @PostMapping("/{id}/join")
    public String joinSession(@AuthenticationPrincipal SecurityUser currentUser,
                              @PathVariable Long id,
                              @RequestParam(value = "from", required = false) String from,
                              RedirectAttributes redirectAttributes) {
        try {
            sessionService.join(id, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Вы записаны на сессию");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return afterSignup(from);
    }

    /**
     * Отмена записи текущего игрока.
     */
    @PostMapping("/{id}/leave")
    public String leaveSession(@AuthenticationPrincipal SecurityUser currentUser,
                               @PathVariable Long id,
                               @RequestParam(value = "from", required = false) String from,
                               RedirectAttributes redirectAttributes) {
        try {
            sessionService.leave(id, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Запись отменена");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return afterSignup(from);
    }

    /**
     * Отмена сессии администратором (только ADMIN).
     */
    @PostMapping("/{id}/cancel")
    public String cancelSession(@PathVariable Long id,
                                RedirectAttributes redirectAttributes) {
        try {
            sessionService.cancel(id);
            redirectAttributes.addFlashAttribute("successMessage", "Сессия отменена");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/sessions";
    }

    /**
     * Удаление сессии администратором (только ADMIN).
     */
    @PostMapping("/{id}/delete")
    public String deleteSession(@PathVariable Long id,
                                RedirectAttributes redirectAttributes) {
        sessionService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Сессия удалена");
        return "redirect:/sessions";
    }

    /**
     * Возврат на ту страницу, откуда нажали кнопку записи.
     * Разрешены только два значения, чтобы исключить open redirect.
     */
    private String afterSignup(String from) {
        return "games".equals(from) ? "redirect:/games" : "redirect:/sessions";
    }
}
