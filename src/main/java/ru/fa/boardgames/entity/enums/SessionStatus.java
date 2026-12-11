package ru.fa.boardgames.entity.enums;

/**
 * Статус игровой сессии.
 *
 *   - SCHEDULED — сессия запланирована, ожидает проведения;
 *   - COMPLETED — сессия проведена (используется в статистике популярности игр);
 *   - CANCELLED — сессия отменена игроком или администратором.
 */
public enum SessionStatus {
    SCHEDULED,
    COMPLETED,
    CANCELLED
}
