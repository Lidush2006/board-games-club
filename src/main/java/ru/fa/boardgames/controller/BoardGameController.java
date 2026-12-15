package ru.fa.boardgames.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.fa.boardgames.config.SecurityUser;
import ru.fa.boardgames.dto.BoardGameDto;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.entity.enums.GameStatus;
import ru.fa.boardgames.service.BoardGameService;
import ru.fa.boardgames.service.GameSessionService;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Контроллер каталога настольных игр.
 *
 * Один из ключевых контроллеров проекта: реализует вывод списка игр
 * с поиском и сортировкой, а также CRUD-операции (добавление, редактирование,
 * удаление) — все операции изменения доступны только роли ADMIN
 * (правило задано в SecurityConfig).
 *
 * Шаблоны Thymeleaf:
 *   - games/list.html — таблица игр с поиском и сортировкой;
 *   - games/form.html — форма добавления/редактирования игры.
 */
@Controller
@RequestMapping("/games")
public class BoardGameController {

    private final BoardGameService boardGameService;
    private final GameSessionService gameSessionService;

    public BoardGameController(BoardGameService boardGameService,
                               GameSessionService gameSessionService) {
        this.boardGameService = boardGameService;
        this.gameSessionService = gameSessionService;
    }

    /**
     * Вывод списка игр с поиском и сортировкой.
     *
     * Параметры (все необязательные):
     *   - query     — подстрока для поиска по названию ИЛИ издателю;
     *   - sortField — поле сортировки (title, publisher, minPlayers, maxPlayers, playTime);
     *   - sortDir   — направление (asc/desc).
     *
     * Поиск и сортировка выполняются в сервисе, который делегирует в репозиторий.
     * Spring Data Sort формирует ORDER BY безопасно (только по whitelist полей сущности),
     * а LIKE-поиск выполняется через параметризованный PreparedStatement —
     * оба механизма защищены от SQL-инъекций на уровне Hibernate.
     *
     * @param query     поисковый запрос
     * @param sortField поле сортировки
     * @param sortDir   направление
     * @param model     модель для шаблона
     */
    @GetMapping
    public String listGames(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "sort", required = false) String sortField,
            @RequestParam(value = "dir", required = false) String sortDir,
            @AuthenticationPrincipal SecurityUser currentUser,
            Model model) {

        // Получение списка игр с применением поиска и сортировки
        List<BoardGame> games = boardGameService.searchAndSort(query, sortField, sortDir);

        model.addAttribute("games", games);
        // Сохраняем параметры в модели для построения ссылок сортировки в шаблоне
        model.addAttribute("query", query != null ? query : "");
        model.addAttribute("sortField", sortField != null ? sortField : "title");
        model.addAttribute("sortDir", sortDir != null ? sortDir : "asc");
        // Обратное направление для переключателя сортировки в заголовках таблицы
        model.addAttribute("reverseDir", "asc".equalsIgnoreCase(sortDir) ? "desc" : "asc");

        // Ближайшая открытая сессия по каждой игре: на карточке каталога
        // показываем дату, свободные места и кнопку "Записаться".
        List<GameSession> openSessions = gameSessionService.findOpen();
        Map<Long, GameSession> sessionByGame = new LinkedHashMap<>();
        for (GameSession session : openSessions) {
            Long gameId = session.getGame().getId();
            GameSession current = sessionByGame.get(gameId);
            // Предпочитаем сессию, где ещё есть места; если все полные - оставляем ближайшую
            if (current == null || (current.isFull() && !session.isFull())) {
                sessionByGame.put(gameId, session);
            }
        }
        model.addAttribute("openSessions", sessionByGame);

        // Идентификаторы сессий, на которые уже записан текущий пользователь
        Set<Long> mySessionIds = new HashSet<>();
        if (currentUser != null) {
            gameSessionService.findByParticipant(currentUser.getId())
                    .forEach(s -> mySessionIds.add(s.getId()));
        }
        model.addAttribute("mySessionIds", mySessionIds);

        // Признак администратора: от него зависит число столбцов в таблице
        boolean isAdmin = currentUser != null && currentUser.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        model.addAttribute("isAdmin", isAdmin);

        return "games/list";
    }

    /**
     * Форма добавления новой игры (только ADMIN).
     */
    @GetMapping("/new")
    public String newGameForm(Model model) {
        BoardGameDto dto = new BoardGameDto();
        model.addAttribute("boardGameDto", dto);
        // Список статусов для выпадающего списка в форме
        model.addAttribute("statuses", GameStatus.values());
        model.addAttribute("pageTitle", "Добавление игры");
        return "games/form";
    }

    /**
     * Сохранение новой игры (только ADMIN).
     *
     * @Valid запускает валидацию BoardGameDto. При ошибках — возврат на форму.
     */
    @PostMapping("/save")
    public String saveGame(@Valid @ModelAttribute("boardGameDto") BoardGameDto dto,
                           BindingResult bindingResult,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("statuses", GameStatus.values());
            model.addAttribute("pageTitle", "Добавление игры");
            return "games/form";
        }
        boardGameService.save(dto);
        redirectAttributes.addFlashAttribute("successMessage",
                "Игра «" + dto.getTitle() + "» успешно сохранена");
        return "redirect:/games";
    }

    /**
     * Форма редактирования игры (только ADMIN).
     */
    @GetMapping("/{id}/edit")
    public String editGameForm(@PathVariable Long id, Model model) {
        BoardGame game = boardGameService.findById(id);
        model.addAttribute("boardGameDto", new BoardGameDto(game));
        model.addAttribute("statuses", GameStatus.values());
        model.addAttribute("pageTitle", "Редактирование игры");
        return "games/form";
    }

    /**
     * Обновление игры (только ADMIN).
     * Идентификатор берётся из пути, что исключает подмену id в теле формы.
     */
    @PostMapping("/{id}/update")
    public String updateGame(@PathVariable Long id,
                             @Valid @ModelAttribute("boardGameDto") BoardGameDto dto,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("statuses", GameStatus.values());
            model.addAttribute("pageTitle", "Редактирование игры");
            return "games/form";
        }
        dto.setId(id); // гарантируем, что обновляется именно запрошенная игра
        boardGameService.save(dto);
        redirectAttributes.addFlashAttribute("successMessage",
                "Игра «" + dto.getTitle() + "» успешно обновлена");
        return "redirect:/games";
    }

    /**
     * Удаление игры (только ADMIN).
     * Используется POST (не GET) — удаление является изменением состояния,
     * GET-запросы не должны иметь побочных эффектов (идемпотентность).
     */
    @PostMapping("/{id}/delete")
    public String deleteGame(@PathVariable Long id,
                             RedirectAttributes redirectAttributes) {
        boardGameService.delete(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Игра удалена");
        return "redirect:/games";
    }
}
