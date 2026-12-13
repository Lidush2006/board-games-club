package ru.fa.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.entity.enums.SessionStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Репозиторий игровых сессий.
 *
 * Содержит методы для выборки сессий пользователя и сессий по конкретной игре,
 * а также для подсчёта количества сессий игры (используется в статистике).
 * Все методы генерируются Spring Data JPA по соглашению об именах.
 */
@Repository
public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

    /**
     * Все сессии пользователя, отсортированные по дате (ближайшие — первыми).
     *
     * @param userId идентификатор пользователя
     * @return список сессий
     */
    List<GameSession> findByUserIdOrderBySessionDateAsc(Long userId);

    /**
     * Все сессии конкретной игры.
     *
     * @param gameId идентификатор игры
     * @return список сессий
     */
    List<GameSession> findByGameIdOrderBySessionDateAsc(Long gameId);

    /**
     * Сессии с указанным статусом, дата которых уже прошла.
     * Используется плановым заданием для перевода завершившихся сессий в COMPLETED.
     *
     * @param status   текущий статус (SCHEDULED)
     * @param dateTime граница времени (обычно «сейчас»)
     * @return список устаревших сессий
     */
    List<GameSession> findByStatusAndSessionDateBefore(SessionStatus status, LocalDateTime dateTime);

    /**
     * Количество сессий игры — для статистики популярности.
     *
     * @param gameId идентификатор игры
     * @return число сессий
     */
    long countByGameId(Long gameId);
}
