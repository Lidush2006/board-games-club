package ru.fa.boardgames.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.enums.GameStatus;

/**
 * DTO (Data Transfer Object) для передачи данных формы добавления/редактирования игры.
 *
 * DTO отделяет слой представления (формы Thymeleaf) от слоя данных (сущность BoardGame):
 *   - форма не раскрывает служебные поля сущности (id, createdAt, sessions);
 *   - валидация концентрируется в DTO, а не «размазывается» по сущности;
 *   - преобразование DTO → Entity выполняется в сервисном слое.
 *
 * Аннотации Jakarta Bean Validation проверяют данные формы при @Valid в контроллере.
 */
public class BoardGameDto {

    /** Идентификатор: null при создании, заполнен при редактировании. */
    private Long id;

    @NotBlank(message = "Название игры обязательно для заполнения")
    private String title;

    @NotBlank(message = "Издатель обязателен для заполнения")
    private String publisher;

    @NotNull(message = "Укажите минимальное количество игроков")
    @Min(value = 1, message = "Минимум 1 игрок")
    private Integer minPlayers;

    @NotNull(message = "Укажите максимальное количество игроков")
    private Integer maxPlayers;

    @NotNull(message = "Укажите время партии")
    @Min(value = 1, message = "Время партии должно быть положительным")
    private Integer playTime;

    private GameStatus status;

    // --- Конструкторы ---

    public BoardGameDto() {
        // Пустой конструктор для привязки данных формы Spring MVC
        this.status = GameStatus.AVAILABLE;
    }

    /**
     * Конвертация сущности в DTO (для формы редактирования).
     *
     * @param game сущность BoardGame
     */
    public BoardGameDto(BoardGame game) {
        this.id = game.getId();
        this.title = game.getTitle();
        this.publisher = game.getPublisher();
        this.minPlayers = game.getMinPlayers();
        this.maxPlayers = game.getMaxPlayers();
        this.playTime = game.getPlayTime();
        this.status = game.getStatus();
    }

    /**
     * Конвертация DTO в сущность для сохранения в БД.
     *
     * @return новый объект BoardGame с полями из DTO
     */
    public BoardGame toEntity() {
        BoardGame game = new BoardGame();
        game.setId(this.id);
        game.setTitle(this.title);
        game.setPublisher(this.publisher);
        game.setMinPlayers(this.minPlayers);
        game.setMaxPlayers(this.maxPlayers);
        game.setPlayTime(this.playTime);
        game.setStatus(this.status != null ? this.status : GameStatus.AVAILABLE);
        return game;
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

    /**
     * Перекрёстная проверка диапазона игроков: максимум не меньше минимума.
     * @AssertTrue добавляет глобальную ошибку формы, если условие нарушено.
     */
    @AssertTrue(message = "Максимальное количество игроков не может быть меньше минимального")
    public boolean isPlayerRangeValid() {
        return minPlayers == null || maxPlayers == null || maxPlayers >= minPlayers;
    }
}
