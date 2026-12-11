package ru.fa.boardgames.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fa.boardgames.dto.GamePopularityDto;

import java.util.List;

/**
 * Сервисный слой для статистики.
 *
 * Агрегирует данные из других сервисов для отображения сводной информации
 * на странице статистики: общее количество игр, пользователей, сессий,
 * топ-5 популярных игр.
 *
 * Не имеет собственного репозитория — делегирует вызовы BoardGameService,
 * UserService, GameSessionService. Это позволяет переиспользовать их логику
 * и не дублировать запросы к БД.
 */
@Service
public class StatisticsService {

    private final BoardGameService boardGameService;
    private final UserService userService;
    private final GameSessionService gameSessionService;

    public StatisticsService(BoardGameService boardGameService,
                             UserService userService,
                             GameSessionService gameSessionService) {
        this.boardGameService = boardGameService;
        this.userService = userService;
        this.gameSessionService = gameSessionService;
    }

    /**
     * Общее количество настольных игр в каталоге.
     */
    @Transactional(readOnly = true)
    public long getTotalGames() {
        return boardGameService.count();
    }

    /**
     * Общее количество зарегистрированных пользователей.
     */
    @Transactional(readOnly = true)
    public long getTotalUsers() {
        return userService.count();
    }

    /**
     * Общее количество игровых сессий.
     */
    @Transactional(readOnly = true)
    public long getTotalSessions() {
        return gameSessionService.count();
    }

    /**
     * Топ-5 популярных игр по числу сессий.
     * Делегирует запрос в BoardGameService, который обращается к репозиторию
     * с JPQL-запросом (GROUP BY + ORDER BY COUNT DESC).
     *
     * @return список DTO: название игры + число сессий
     */
    @Transactional(readOnly = true)
    public List<GamePopularityDto> getTop5PopularGames() {
        return boardGameService.getTop5PopularGames();
    }
}
