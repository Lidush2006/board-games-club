package ru.fa.boardgames.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ru.fa.boardgames.entity.enums.GameStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Сущность "Настольная игра" — отображение на таблицу board_games.
 *
 * Это ключевая сущность предметной области: каталог игр клуба.
 * Аннотации валидации (jakarta.validation.constraints.*) обеспечивают
 * проверку данных на уровне формы и перед сохранением в БД:
 *   - @NotBlank — строка не null и не пустая/только из пробелов;
 *   - @NotNull  — значение не null;
 *   - @Min      — числовое значение не меньше указанного.
 *
 * Связь "один-ко-многим" с GameSession: у игры много сессий.
 */
@Entity
@Table(name = "board_games")
public class BoardGame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotBlank(message = "Название игры обязательно для заполнения")
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @NotBlank(message = "Издатель обязателен для заполнения")
    @Column(name = "publisher", nullable = false, length = 150)
    private String publisher;

    @NotNull(message = "Укажите минимальное количество игроков")
    @Min(value = 1, message = "Минимум 1 игрок")
    @Column(name = "min_players", nullable = false)
    private Integer minPlayers;

    @NotNull(message = "Укажите максимальное количество игроков")
    @Column(name = "max_players", nullable = false)
    private Integer maxPlayers;

    @NotNull(message = "Укажите время партии")
    @Min(value = 1, message = "Время партии должно быть положительным")
    @Column(name = "play_time", nullable = false)
    private Integer playTime; // в минутах

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private GameStatus status = GameStatus.AVAILABLE;

    /** Сессии, в которых участвует игра. mappedBy = "game" — связь ведёт GameSession. */
    @OneToMany(mappedBy = "game", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    private List<GameSession> sessions = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // --- Конструкторы ---

    public BoardGame() {
        // Обязательный конструктор по умолчанию для JPA
    }

    public BoardGame(String title, String publisher, Integer minPlayers,
                     Integer maxPlayers, Integer playTime, GameStatus status) {
        this.title = title;
        this.publisher = publisher;
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
        this.playTime = playTime;
        this.status = status;
    }

    // --- Геттеры и сеттеры ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }

    public Integer getMinPlayers() { return minPlayers; }
    public void setMinPlayers(Integer minPlayers) { this.minPlayers = minPlayers; }

    public Integer getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(Integer maxPlayers) { this.maxPlayers = maxPlayers; }

    public Integer getPlayTime() { return playTime; }
    public void setPlayTime(Integer playTime) { this.playTime = playTime; }

    public GameStatus getStatus() { return status; }
    public void setStatus(GameStatus status) { this.status = status; }

    public List<GameSession> getSessions() { return sessions; }
    public void setSessions(List<GameSession> sessions) { this.sessions = sessions; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    /**
     * Удобный метод для расчёта диапазона игроков в виде строки "2–5".
     * Используется в шаблонах Thymeleaf.
     */
    public String getPlayerRange() {
        return minPlayers + "–" + maxPlayers;
    }

    @Override
    public String toString() {
        return "BoardGame{id=" + id + ", title='" + title + "', publisher='" + publisher +
               "', players=" + getPlayerRange() + ", playTime=" + playTime + "min, status=" + status + "}";
    }
}
