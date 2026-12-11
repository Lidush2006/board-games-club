package ru.fa.boardgames.exception;

/**
 * Исключение нарушения бизнес-правил.
 *
 * Применяется, когда операция синтаксически корректна, но нарушает логику предметной области:
 *   - регистрация с уже занятым логином;
 *   - запись на сессию в прошлом;
 *   - попытка отменить чужую сессию.
 *
 * Глобальный обработчик преобразует его в HTTP 400 с понятным сообщением.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
