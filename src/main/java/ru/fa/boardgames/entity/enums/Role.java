package ru.fa.boardgames.entity.enums;

/**
 * Роли пользователей системы.
 *
 * Используется в Spring Security для разграничения доступа:
 *   - ADMIN  — полный доступ: управление каталогом игр, пользователями, сессиями;
 *   - PLAYER — ограниченный доступ: просмотр каталога, запись на игровые сессии.
 *
 * В БД хранится как строка ('ADMIN' / 'PLAYER') благодаря @Enumerated(EnumType.STRING).
 * Имена ролей в Spring Security имеют префикс ROLE_ (ROLE_ADMIN, ROLE_PLAYER).
 */
public enum Role {
    ADMIN,
    PLAYER
}
