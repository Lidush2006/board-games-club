package ru.fa.boardgames.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.fa.boardgames.config.SecurityUser;
import ru.fa.boardgames.dto.GameSessionDto;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.service.BoardGameService;
import ru.fa.boardgames.service.GameSessionService;

import java.util.List;

/**
 * Контроллер игровых сессий.
 *
 * Реализует:
 *   - просмотр списка сессий (для аутентифицированного пользователя — свои сессии;
 *     для администратора — все сессии);
 *   - запись на новую сессию (POST /sessions/signUp);
 *   - отмену сессии (POST /sessions/{id}/cancel) — пользователь может отменять
 *     только свои сессии, администратор — любую.
 *
 * Текущий пользователь извлекается через @AuthenticationPrincipal SecurityUser,
 * что исключает повторный запрос к БД для получения id.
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
     * Страница со списком сессий и формой записи.
     *
     * @param currentUser аутентифицированный пользователь (внедряется Spring Security)
     * @param model        модель
     */
    @GetMapping
    public String listSessions(@org.springframework.security.core.annotation.AuthenticationPrincipal
                               SecurityUser currentUser,
                               Model model) {
        // Игрок видит свои сессии, администратор — все сессии клуба
        List<GameSession> mySessions = loadVisibleSessions(currentUser);
        model.addAttribute("mySessions", mySessions);

        // Список только доступных игр — для выпадающего списка в форме записи
        List<BoardGame> games = boardGameService.findAvailable();
        model.addAttribute("games", games);

        // Пустой DTO для формы записи
        model.addAttribute("sessionDto", new GameSessionDto());

        return "sessions/list";
    }

    /**
     * Обработка записи на сессию.
     *
     * @Valid валидирует GameSessionDto (gameId, @Future sessionDate).
     * При ошибке — возврат на страницу с подсветкой.
     */
    @PostMapping("/signUp")
    public String signUp(
            @org.springframework.security.core.annotation.AuthenticationPrincipal SecurityUser currentUser,
            @Valid @ModelAttribute("sessionDto") GameSessionDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            // При ошибке валидации — повторно загружаем данные для формы
            model.addAttribute("mySessions", loadVisibleSessions(currentUser));
            model.addAttribute("games", boardGameService.findAvailable());
            model.addAttribute("errorMessage", "Проверьте корректность данных формы");
            return "sessions/list";
        }

        try {
            sessionService.signUp(dto, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Вы успешно записаны на сессию");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/sessions";
    }

    /**
     * Отмена сессии текущим пользователем.
     * Сервис проверяет, что сессия принадлежит пользователю.
     */
    @PostMapping("/{id}/cancel")
    public String cancelSession(
            @org.springframework.security.core.annotation.AuthenticationPrincipal SecurityUser currentUser,
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            sessionService.cancelByUser(id, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Сессия отменена");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/sessions";
    }

    /**
     * Удаление сессии администратором.
     */
    @PostMapping("/{id}/delete")
    public String deleteSession(@PathVariable Long id,
                                RedirectAttributes redirectAttributes) {
        sessionService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage", "Сессия удалена");
        return "redirect:/sessions";
    }

    /**
     * Набор сессий, отображаемый текущему пользователю:
     * администратор видит все сессии клуба, игрок — только свои.
     */
    private List<GameSession> loadVisibleSessions(SecurityUser user) {
        boolean isAdmin = user.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return isAdmin ? sessionService.findAll() : sessionService.findByUser(user.getId());
    }
}
