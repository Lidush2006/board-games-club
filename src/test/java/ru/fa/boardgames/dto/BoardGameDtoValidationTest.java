package ru.fa.boardgames.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тесты валидации формы игры.
 *
 * Проверяют аннотации Jakarta Bean Validation, которые срабатывают
 * при отправке формы с аннотацией @Valid в контроллере.
 */
class BoardGameDtoValidationTest {

    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private BoardGameDto validDto() {
        BoardGameDto dto = new BoardGameDto();
        dto.setTitle("Каркассон");
        dto.setPublisher("Hans im Glück");
        dto.setMinPlayers(2);
        dto.setMaxPlayers(5);
        dto.setPlayTime(45);
        return dto;
    }

    @Test
    @DisplayName("Корректная форма не содержит ошибок")
    void validDtoHasNoViolations() {
        assertTrue(validator.validate(validDto()).isEmpty());
    }

    @Test
    @DisplayName("Максимум меньше минимума - ошибка диапазона игроков")
    void maxLessThanMinProducesRangeError() {
        BoardGameDto dto = validDto();
        dto.setMaxPlayers(1);

        Set<ConstraintViolation<BoardGameDto>> violations = validator.validate(dto);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("playerRangeValid")));
        assertTrue(violations.stream()
                .anyMatch(v -> v.getMessage().contains("не может быть меньше минимального")));
    }

    @Test
    @DisplayName("Пустое название игры отклоняется")
    void blankTitleIsRejected() {
        BoardGameDto dto = validDto();
        dto.setTitle("   ");

        Set<ConstraintViolation<BoardGameDto>> violations = validator.validate(dto);

        assertEquals(1, violations.size());
        assertEquals("title", violations.iterator().next().getPropertyPath().toString());
    }

    @Test
    @DisplayName("Нулевое время партии отклоняется")
    void zeroPlayTimeIsRejected() {
        BoardGameDto dto = validDto();
        dto.setPlayTime(0);

        Set<ConstraintViolation<BoardGameDto>> violations = validator.validate(dto);

        assertTrue(violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("playTime")));
    }
}
