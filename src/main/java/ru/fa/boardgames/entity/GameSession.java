package ru.fa.boardgames.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import ru.fa.boardgames.entity.enums.SessionStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Сущность "Игровая сессия" — отображение на таблицу game_sessions.
 *
 * Связующая сущность между User и BoardGame (отношение "многие-к-одному"
 * с обеих сторон). Реализует запись игрока на конкретную игру.
 *
 * Внешние ключи:
 *   - game_id → board_games.id (ON DELETE CASCADE)
 *   - user_id → users.id       (ON DELETE CASCADE)
 *
 * Аннотация @Future гарантирует, что дата сессии при создании — в будущем.
 */
@Entity
@Table(name = "game_sessions")
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /**
     * Связь "многие-к-одному" с игрой.
     * FetchType.LAZY — игра подгружается только при обращении (избегаем N+1
     * при грамотной настройке запросов в репозитории через JOIN FETCH).
     * @JoinColumn указывает имя колонки внешнего ключа.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    @NotNull(message = "Игра должна быть выбрана")
    private BoardGame game;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @NotNull(message = "Игрок должен быть указан")
    private User user;

    @Future(message = "Дата сессии должна быть в будущем")
    @Column(name = "session_date", nullable = false)
    private LocalDateTime sessionDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SessionStatus status = SessionStatus.SCHEDULED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // --- Конструкторы ---

    public GameSession() {
        // Конструктор по умолчанию для JPA
    }

    public GameSession(BoardGame game, User user, LocalDateTime sessionDate, SessionStatus status) {
        this.game = game;
        this.user = user;
        this.sessionDate = sessionDate;
        this.status = status;
    }

    // --- Геттеры и сеттеры ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BoardGame getGame() { return game; }
    public void setGame(BoardGame game) { this.game = game; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public LocalDateTime getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDateTime sessionDate) { this.sessionDate = sessionDate; }

    public SessionStatus getStatus() { return status; }
    public void setStatus(SessionStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "GameSession{id=" + id + ", game=" + (game != null ? game.getTitle() : "null") +
               ", user=" + (user != null ? user.getUsername() : "null") +
               ", sessionDate=" + sessionDate + ", status=" + status + "}";
    }

    /**
     * Заглушка списка для совместимости с Thymeleaf (избегает NPE в шаблонах).
     * Не участвует в маппинге.
     */
    @Transient
    public List<GameSession> getEmptyList() { return new ArrayList<>(); }
}
