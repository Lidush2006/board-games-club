package ru.fa.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.fa.boardgames.entity.GameSession;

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
     * Количество сессий игры — для статистики популярности.
     *
     * @param gameId идентификатор игры
     * @return число сессий
     */
    long countByGameId(Long gameId);
}
