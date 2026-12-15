package ru.fa.boardgames.entity;

import jakarta.persistence.*;
import ru.fa.boardgames.entity.enums.SessionStatus;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Сущность "Игровая сессия" - отображение на таблицу game_sessions.
 *
 * Сессия - это конкретное мероприятие клуба: игра, дата и время, место
 * проведения (в клубе или онлайн в Discord), ограничение по числу мест
 * и список записавшихся игроков. Одна игра может проводиться много раз,
 * а один игрок может записаться на любое количество сессий.
 *
 * Связи:
 *   - game_id       -> board_games.id (много сессий у одной игры);
 *   - organizer_id  -> users.id (кто создал сессию, обычно администратор);
 *   - session_participants - промежуточная таблица "сессия - участники".
 */
@Entity
@Table(name = "game_sessions")
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** Игра, которой посвящена сессия. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private BoardGame game;

    /** Организатор сессии (администратор клуба). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    /** Дата и время проведения. */
    @Column(name = "session_date", nullable = false)
    private LocalDateTime sessionDate;

    /** Максимальное число участников. */
    @Column(name = "max_players", nullable = false)
    private Integer maxPlayers;

    /** true - сессия проходит онлайн (в Discord), false - в клубе. */
    @Column(name = "online", nullable = false)
    private boolean online;

    /** Ссылка-приглашение в Discord (заполняется для онлайн-сессий). */
    @Column(name = "discord_link", length = 255)
    private String discordLink;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SessionStatus status = SessionStatus.SCHEDULED;

    /**
     * Записавшиеся игроки. Set исключает повторную запись одного человека,
     * @OrderBy выводит участников по алфавиту.
     */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "session_participants",
            joinColumns = @JoinColumn(name = "session_id"),
            inverseJoinColumns = @JoinColumn(name = "user_id")
    )
    @OrderBy("fullName ASC")
    private Set<User> participants = new LinkedHashSet<>();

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

    public GameSession(BoardGame game, User organizer, LocalDateTime sessionDate,
                       Integer maxPlayers, boolean online, String discordLink,
                       SessionStatus status) {
        this.game = game;
        this.organizer = organizer;
        this.sessionDate = sessionDate;
        this.maxPlayers = maxPlayers;
        this.online = online;
        this.discordLink = discordLink;
        this.status = status;
    }

    // --- Геттеры и сеттеры ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BoardGame getGame() { return game; }
    public void setGame(BoardGame game) { this.game = game; }

    public User getOrganizer() { return organizer; }
    public void setOrganizer(User organizer) { this.organizer = organizer; }

    public LocalDateTime getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDateTime sessionDate) { this.sessionDate = sessionDate; }

    public Integer getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(Integer maxPlayers) { this.maxPlayers = maxPlayers; }

    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }

    public String getDiscordLink() { return discordLink; }
    public void setDiscordLink(String discordLink) { this.discordLink = discordLink; }

    public SessionStatus getStatus() { return status; }
    public void setStatus(SessionStatus status) { this.status = status; }

    public Set<User> getParticipants() { return participants; }
    public void setParticipants(Set<User> participants) { this.participants = participants; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    // --- Вычисляемые свойства для шаблонов ---

    /** Сколько человек уже записалось. */
    public int getParticipantsCount() {
        return participants != null ? participants.size() : 0;
    }

    /** Сколько свободных мест осталось. */
    public int getPlacesLeft() {
        if (maxPlayers == null) {
            return 0;
        }
        return Math.max(0, maxPlayers - getParticipantsCount());
    }

    /** Мест больше нет. */
    public boolean isFull() {
        return maxPlayers != null && getParticipantsCount() >= maxPlayers;
    }

    /** Сессия ещё не прошла и не отменена. */
    public boolean isUpcoming() {
        return sessionDate != null
                && status == SessionStatus.SCHEDULED
                && sessionDate.isAfter(LocalDateTime.now());
    }

    /** На сессию можно записаться: она предстоит и есть свободные места. */
    public boolean isOpenForSignup() {
        return isUpcoming() && !isFull();
    }

    /** Записан ли конкретный пользователь. */
    public boolean isParticipant(Long userId) {
        return participants != null && userId != null
                && participants.stream().anyMatch(u -> userId.equals(u.getId()));
    }

    @Override
    public String toString() {
        return "GameSession{id=" + id + ", game=" + (game != null ? game.getTitle() : "null") +
               ", date=" + sessionDate + ", participants=" + getParticipantsCount() +
               "/" + maxPlayers + ", online=" + online + ", status=" + status + "}";
    }
}
