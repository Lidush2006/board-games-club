package ru.fa.boardgames.exception;

/**
 * Исключение "ресурс не найден".
 *
 * Бросается сервисным слоем, когда запрошенная сущность отсутствует в БД
 * (например, при редактировании игры с несуществующим id).
 * Глобальный обработчик преобразует его в HTTP 404 и показывает пользователю
 * понятную страницу ошибки вместо стандартной 500.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String entityName, Long id) {
        super(entityName + " с идентификатором " + id + " не найден(а)");
    }

    /**
     * Конструктор для поиска по строковому идентификатору (например, по логину пользователя).
     *
     * @param entityName  имя сущности (для понятного сообщения)
     * @param identifier  строковый идентификатор (логин, название и т.п.)
     */
    public ResourceNotFoundException(String entityName, String identifier) {
        super(entityName + " '" + identifier + "' не найден(а)");
    }
}
