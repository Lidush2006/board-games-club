package ru.fa.boardgames.entity.enums;

/**
 * Статус настольной игры в каталоге клуба.
 *
 *   - AVAILABLE   — игра доступна для записи на сессии;
 *   - RESERVED    — игра забронирована (временно недоступна);
 *   - MAINTENANCE — игра на обслуживании (повреждена, комплектуется).
 *
 * Хранится в БД как строка через @Enumerated(EnumType.STRING).
 */
public enum GameStatus {
    AVAILABLE,
    RESERVED,
    MAINTENANCE
}
