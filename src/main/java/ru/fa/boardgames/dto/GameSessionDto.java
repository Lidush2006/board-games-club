package ru.fa.boardgames.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import ru.fa.boardgames.entity.enums.SessionStatus;

import java.time.LocalDateTime;

/**
 * DTO для формы записи на игровую сессию.
 *
 * Содержит только идентификатор игры и дату — пользователь (игрок) выбирает игру
 * из списка и указывает желаемую дату. Идентификатор игрока подставляется
 * из аутентифицированного пользователя в контроллере/сервисе.
 */
public class GameSessionDto {

    @NotNull(message = "Выберите игру")
    private Long gameId;

    @Future(message = "Дата сессии должна быть в будущем")
    @NotNull(message = "Укажите дату сессии")
    private LocalDateTime sessionDate;

    private SessionStatus status;

    // --- Конструкторы ---

    public GameSessionDto() {
        this.status = SessionStatus.SCHEDULED;
    }

    // --- Геттеры и сеттеры ---

    public Long getGameId() { return gameId; }
    public void setGameId(Long gameId) { this.gameId = gameId; }

    public LocalDateTime getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDateTime sessionDate) { this.sessionDate = sessionDate; }

    public SessionStatus getStatus() { return status; }
    public void setStatus(SessionStatus status) { this.status = status; }
}
