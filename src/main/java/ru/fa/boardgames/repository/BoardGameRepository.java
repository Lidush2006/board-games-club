package ru.fa.boardgames.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.fa.boardgames.dto.GamePopularityDto;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.enums.GameStatus;

import java.util.List;

/**
 * Репозиторий настольных игр.
 *
 * Содержит как стандартные методы JpaRepository (save, findById, findAll, delete),
 * так и методы для поиска и сортировки, генерируемые Spring Data JPA по имени метода,
 * и один кастомный JPQL-запрос для топ-5 популярных игр.
 *
 * Все запросы используют параметры (по имени через @Param или позиционно),
 * Hibernate подставляет их в PreparedStatement — защита от SQL-инъекций обеспечена на уровне ORM.
 */
@Repository
public interface BoardGameRepository extends JpaRepository<BoardGame, Long> {

    /**
     * Поиск игр по названию ИЛИ издателю (без учёта регистра).
     * Метод Spring Data по имени: Containing + IgnoreCase → SQL LIKE '%...%' с LOWER().
     *
     * Если один из параметров null/пустой, используется OR: находятся игры,
     * совпадающие хотя бы по одному полю. Для пустого запроса возвращается весь список.
     *
     * @param title     подстрока названия (может быть null)
     * @param publisher подстрока издателя (может быть null)
     * @param sort      параметры сортировки
     * @return список найденных игр
     */
    List<BoardGame> findByTitleContainingIgnoreCaseOrPublisherContainingIgnoreCase(
            String title, String publisher, Sort sort);

    /** Игры с заданным статусом (для выпадающего списка записи на сессию). */
    List<BoardGame> findByStatusOrderByTitleAsc(GameStatus status);

    /**
     * Топ-5 популярных игр по числу игровых сессий.
     *
     * JPQL-запрос с JOIN агрегирует сессии по игре, считает их количество,
     * сортирует по убыванию и ограничивает пятью записями.
     *
     * Проекция в GamePopularityDto (title, sessionCount) реализуется через
     * конструкторное выражение SELECT new ru.fa.boardgames.dto.GamePopularityDto(...).
     * Hibernate генерирует корректный SQL с GROUP BY и ORDER BY COUNT(*) DESC LIMIT 5.
     *
     * @return список из 5 DTO: название игры + количество сессий
     */
    @Query("SELECT new ru.fa.boardgames.dto.GamePopularityDto(g.title, COUNT(s.id)) " +
           "FROM BoardGame g LEFT JOIN g.sessions s " +
           "GROUP BY g.id, g.title " +
           "ORDER BY COUNT(s.id) DESC, g.title ASC")
    List<GamePopularityDto> findTop5PopularGames(Pageable pageable);
}
