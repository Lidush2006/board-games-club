package ru.fa.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.entity.enums.SessionStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Репозиторий игровых сессий.
 *
 * Содержит выборки открытых сессий, сессий конкретного участника,
 * всех сессий для администратора и планового завершения прошедших встреч.
 */
@Repository
public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

    /**
     * Открытые (предстоящие) сессии с указанным статусом, ближайшие - первыми.
     */
    List<GameSession> findByStatusAndSessionDateAfterOrderBySessionDateAsc(
            SessionStatus status, LocalDateTime dateTime);

    /**
     * Сессии, которые уже начались, но всё ещё отмечены как SCHEDULED.
     * Используются плановым заданием для перевода в COMPLETED.
     */
    List<GameSession> findByStatusAndSessionDateBefore(
            SessionStatus status, LocalDateTime dateTime);

    /**
     * Все сессии, в которых участвует пользователь.
     */
    @Query("SELECT DISTINCT s FROM GameSession s JOIN s.participants p " +
           "WHERE p.id = :userId ORDER BY s.sessionDate ASC")
    List<GameSession> findByParticipantId(@Param("userId") Long userId);

    /**
     * Все сессии по убыванию даты - для администратора.
     */
    List<GameSession> findAllByOrderBySessionDateDesc();

    /**
     * Все сессии конкретной игры.
     */
    List<GameSession> findByGameIdOrderBySessionDateAsc(Long gameId);

    /**
     * Количество сессий игры - для статистики популярности.
     */
    long countByGameId(Long gameId);
}
