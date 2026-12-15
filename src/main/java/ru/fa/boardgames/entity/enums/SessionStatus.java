package ru.fa.boardgames.entity.enums;

/**
 * Статус игровой сессии.
 *
 *   - SCHEDULED - сессия запланирована, идёт набор игроков;
 *   - COMPLETED - сессия проведена (учитывается в статистике);
 *   - CANCELLED - сессия отменена администратором.
 *
 * В базе данных хранится английское имя константы, а в интерфейсе
 * показывается русская подпись {@code label}.
 */
public enum SessionStatus {
    SCHEDULED("Идёт набор"),
    COMPLETED("Завершена"),
    CANCELLED("Отменена");

    private final String label;

    SessionStatus(String label) {
        this.label = label;
    }

    /** Русская подпись для интерфейса. */
    public String getLabel() {
        return label;
    }
}
