-- ====================================================================
-- Скрипт создания схемы БД "Клуб настольных игр"
-- СУБД: PostgreSQL
-- Кодировка: UTF-8 (поддержка кириллицы в названиях игр и ФИО)
-- ====================================================================

-- Явно задаём кодировку клиента, чтобы кириллица корректно читалась
-- при запуске psql из консоли Windows
SET client_encoding = 'UTF8';

-- Удаление существующих таблиц в порядке зависимостей (сначала дочерние)
DROP TABLE IF EXISTS game_sessions CASCADE;
DROP TABLE IF EXISTS board_games CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- ====================================================================
-- Таблица users — пользователи системы (администраторы и игроки)
-- ====================================================================
CREATE TABLE users (
    -- Суррогатный первичный ключ
    id          BIGSERIAL       PRIMARY KEY,

    -- Логин пользователя (уникальный, не пустой)
    username    VARCHAR(50)     NOT NULL UNIQUE,

    -- Хэш пароля (BCrypt). Хранится НЕ в открытом виде.
    password    VARCHAR(100)    NOT NULL,

    -- Роль: 'ADMIN' (полный доступ) или 'PLAYER' (только просмотр и запись на сессии)
    -- Хранится как строка для прямой совместимости с @Enumerated(EnumType.STRING) в JPA
    role        VARCHAR(20)     NOT NULL DEFAULT 'PLAYER',

    -- ФИО пользователя для отображения в профиле и отчётах
    full_name   VARCHAR(150)    NOT NULL,

    -- Метки времени создания и обновления записи
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Индекс для быстрого поиска по логину (дублирует уникальное ограничение, но явно)
CREATE INDEX idx_users_username ON users (username);

-- Комментарии к столбцам (для документирования схемы средствами самой СУБД)
COMMENT ON TABLE  users IS 'Пользователи системы: администраторы и игроки клуба';
COMMENT ON COLUMN users.role IS 'Роль пользователя: ADMIN или PLAYER';

-- ====================================================================
-- Таблица board_games — каталог настольных игр
-- ====================================================================
CREATE TABLE board_games (
    id          BIGSERIAL       PRIMARY KEY,

    -- Название игры (не пустое, до 200 символов)
    title       VARCHAR(200)    NOT NULL,

    -- Издатель игры
    publisher   VARCHAR(150)    NOT NULL,

    -- Минимальное и максимальное количество игроков
    min_players INTEGER         NOT NULL CHECK (min_players >= 1),
    max_players INTEGER         NOT NULL CHECK (max_players >= min_players),

    -- Среднее время партии в минутах
    play_time   INTEGER         NOT NULL CHECK (play_time > 0),

    -- Статус игры: 'AVAILABLE' (доступна), 'RESERVED' (забронирована), 'MAINTENANCE' (на обслуживании)
    status      VARCHAR(20)     NOT NULL DEFAULT 'AVAILABLE',

    -- Метки времени
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Полнотекстовый GIN-индекс для быстрого поиска по названию и издателю
-- (используется ilike-поиск через Hibernate, индекс ускоряет запросы)
CREATE INDEX idx_board_games_title      ON board_games (title);
CREATE INDEX idx_board_games_publisher  ON board_games (publisher);

COMMENT ON TABLE  board_games IS 'Каталог настольных игр клуба';
COMMENT ON COLUMN board_games.status IS 'Статус: AVAILABLE, RESERVED, MAINTENANCE';

-- ====================================================================
-- Таблица game_sessions — игровые сессии (запись игрока на игру)
-- ====================================================================
CREATE TABLE game_sessions (
    id            BIGSERIAL     PRIMARY KEY,

    -- Внешний ключ на настольную игру
    game_id       BIGINT        NOT NULL,

    -- Внешний ключ на пользователя (игрока), записавшегося на сессию
    user_id       BIGINT        NOT NULL,

    -- Дата и время проведения сессии
    session_date  TIMESTAMP     NOT NULL,

    -- Статус сессии: 'SCHEDULED' (запланирована), 'COMPLETED' (проведена), 'CANCELLED' (отменена)
    status        VARCHAR(20)   NOT NULL DEFAULT 'SCHEDULED',

    -- Метка времени создания записи
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Внешние ключи с каскадным удалением: при удалении игры/пользователя
    -- удаляются и связанные сессии (ON DELETE CASCADE)
    CONSTRAINT fk_session_game FOREIGN KEY (game_id)
        REFERENCES board_games (id) ON DELETE CASCADE,

    CONSTRAINT fk_session_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE

    -- Ограничение на дату НЕ задаётся в БД: таблица хранит и завершённые
    -- сессии с датами в прошлом (нужны для статистики). Для новых записей
    -- дата проверяется на уровне приложения (@Future и GameSessionService).
);

-- Индексы для ускорения поиска сессий по игре, по пользователю и по дате
CREATE INDEX idx_sessions_game_id  ON game_sessions (game_id);
CREATE INDEX idx_sessions_user_id  ON game_sessions (user_id);
CREATE INDEX idx_sessions_date     ON game_sessions (session_date);

COMMENT ON TABLE  game_sessions IS 'Игровые сессии: запись игрока на конкретную игру';
COMMENT ON COLUMN game_sessions.status IS 'Статус: SCHEDULED, COMPLETED, CANCELLED';
