package ru.fa.boardgames.entity.enums;

/**
 * Статус настольной игры в каталоге клуба.
 *
 *   - AVAILABLE   - игра доступна для записи на сессии;
 *   - RESERVED    - игра забронирована (временно недоступна);
 *   - MAINTENANCE - игра на обслуживании (повреждена, комплектуется).
 *
 * В базе данных хранится английское имя константы
 * (см. {@code @Enumerated(EnumType.STRING)}), а посетителю показывается
 * русская подпись из поля {@code label}.
 */
public enum GameStatus {
    AVAILABLE("Доступна"),
    RESERVED("Забронирована"),
    MAINTENANCE("На обслуживании");

    private final String label;

    GameStatus(String label) {
        this.label = label;
    }

    /** Русская подпись для интерфейса. */
    public String getLabel() {
        return label;
    }
}
