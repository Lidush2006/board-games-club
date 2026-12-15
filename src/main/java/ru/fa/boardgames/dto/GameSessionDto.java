package ru.fa.boardgames.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * DTO для формы создания игровой сессии.
 *
 * Администратор выбирает игру, дату и время, число мест и формат проведения.
 * Если сессия онлайн, дополнительно указывается ссылка-приглашение в Discord.
 */
public class GameSessionDto {

    @NotNull(message = "Выберите игру")
    private Long gameId;

    @NotNull(message = "Укажите дату и время сессии")
    @Future(message = "Дата сессии должна быть в будущем")
    private LocalDateTime sessionDate;

    @NotNull(message = "Укажите количество мест")
    @Min(value = 1, message = "Должно быть хотя бы одно место")
    @Max(value = 20, message = "Не больше 20 мест")
    private Integer maxPlayers = 4;

    /** true - сессия проходит онлайн в Discord. */
    private boolean online;

    @Size(max = 255, message = "Ссылка слишком длинная")
    private String discordLink;

    // --- Геттеры и сеттеры ---

    public Long getGameId() { return gameId; }
    public void setGameId(Long gameId) { this.gameId = gameId; }

    public LocalDateTime getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDateTime sessionDate) { this.sessionDate = sessionDate; }

    public Integer getMaxPlayers() { return maxPlayers; }
    public void setMaxPlayers(Integer maxPlayers) { this.maxPlayers = maxPlayers; }

    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }

    public String getDiscordLink() { return discordLink; }
    public void setDiscordLink(String discordLink) { this.discordLink = discordLink; }
}
