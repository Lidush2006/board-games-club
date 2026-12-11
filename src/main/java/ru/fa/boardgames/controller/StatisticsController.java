package ru.fa.boardgames.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import ru.fa.boardgames.dto.GamePopularityDto;
import ru.fa.boardgames.service.StatisticsService;

import java.util.List;

/**
 * Контроллер страницы статистики.
 *
 * Отображает сводные показатели:
 *   - общее количество игр в каталоге;
 *   - общее количество пользователей;
 *   - общее количество сессий;
 *   - топ-5 популярных игр (по числу сессий) в виде CSS-гистограммы.
 *
 * Гистограмма рисуется в шаблоне stats.html чистым CSS (высота столбцов
 * пропорциональна числу сессий) — без JavaScript-библиотек, что соответствует
 * требованию методички о «простой гистограмме».
 */
@Controller
@RequestMapping("/stats")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public String statisticsPage(Model model) {
        // Сводные показатели
        model.addAttribute("totalGames", statisticsService.getTotalGames());
        model.addAttribute("totalUsers", statisticsService.getTotalUsers());
        model.addAttribute("totalSessions", statisticsService.getTotalSessions());

        // Топ-5 популярных игр: список DTO {gameTitle, sessionCount}
        List<GamePopularityDto> topGames = statisticsService.getTop5PopularGames();
        model.addAttribute("topGames", topGames);

        // Максимум сессий среди топ-5 — для расчёта высоты столбцов гистограммы в шаблоне
        long maxCount = topGames.stream()
                .mapToLong(GamePopularityDto::getSessionCount)
                .max()
                .orElse(1L); // минимум 1, чтобы избежать деления на 0
        model.addAttribute("maxCount", maxCount);

        return "stats";
    }
}
