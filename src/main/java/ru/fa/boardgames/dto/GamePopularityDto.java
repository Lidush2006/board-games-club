package ru.fa.boardgames.dto;

/**
 * DTO для проекции результата статистического запроса "топ-5 популярных игр".
 *
 * Используется в кастомном JPQL-запросе BoardGameRepository.findTop5PopularGames()
 * через конструкторное выражение SELECT new ru.fa.boardgames.dto.GamePopularityDto(...).
 *
 * Поля:
 *   - gameTitle      — название игры (для подписи столбца гистограммы);
 *   - sessionCount   — количество сессий с этой игрой (высота столбца гистограммы).
 *
 * Класс-immutable: поля final, конструктор принимает все аргументы.
 */
public class GamePopularityDto {

    private final String gameTitle;
    private final Long sessionCount;

    /**
     * Конструктор, используемый Hibernate для создания проекции из строки результата.
     *
     * @param gameTitle    название игры
     * @param sessionCount количество сессий
     */
    public GamePopularityDto(String gameTitle, Long sessionCount) {
        this.gameTitle = gameTitle;
        this.sessionCount = sessionCount;
    }

    public String getGameTitle() { return gameTitle; }

    public Long getSessionCount() { return sessionCount; }

    @Override
    public String toString() {
        return gameTitle + ": " + sessionCount + " сессий";
    }
}
