-- ====================================================================
-- Скрипт создания схемы БД "Клуб настольных игр"
-- СУБД: PostgreSQL
-- Кодировка: UTF-8 (поддержка кириллицы в названиях игр и ФИО)
-- ====================================================================

-- Явно задаём кодировку клиента, чтобы кириллица корректно читалась
-- при запуске psql из консоли Windows
SET client_encoding = 'UTF8';

-- Удаление существующих таблиц в порядке зависимостей (сначала дочерние)
DROP TABLE IF EXISTS session_participants CASCADE;
DROP TABLE IF EXISTS game_sessions CASCADE;
DROP TABLE IF EXISTS board_games CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- ====================================================================
-- Таблица users - пользователи системы (администраторы и игроки)
-- ====================================================================
CREATE TABLE users (
    id          BIGSERIAL       PRIMARY KEY,
    username    VARCHAR(50)     NOT NULL UNIQUE,
    password    VARCHAR(100)    NOT NULL,
    role        VARCHAR(20)     NOT NULL DEFAULT 'PLAYER',
    full_name   VARCHAR(150)    NOT NULL,
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_username ON users (username);

COMMENT ON TABLE  users IS 'Пользователи системы: администраторы и игроки клуба';
COMMENT ON COLUMN users.role IS 'Роль пользователя: ADMIN или PLAYER';

-- ====================================================================
-- Таблица board_games - каталог настольных игр
-- ====================================================================
CREATE TABLE board_games (
    id          BIGSERIAL       PRIMARY KEY,
    title       VARCHAR(200)    NOT NULL,
    publisher   VARCHAR(150)    NOT NULL,
    min_players INTEGER         NOT NULL CHECK (min_players >= 1),
    max_players INTEGER         NOT NULL CHECK (max_players >= min_players),
    play_time   INTEGER         NOT NULL CHECK (play_time > 0),
    status      VARCHAR(20)     NOT NULL DEFAULT 'AVAILABLE',
    created_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_board_games_title      ON board_games (title);
CREATE INDEX idx_board_games_publisher  ON board_games (publisher);

COMMENT ON TABLE  board_games IS 'Каталог настольных игр клуба';
COMMENT ON COLUMN board_games.status IS 'Статус: AVAILABLE, RESERVED, MAINTENANCE';

-- ====================================================================
-- Таблица game_sessions - игровые сессии (мероприятия клуба)
-- ====================================================================
CREATE TABLE game_sessions (
    id            BIGSERIAL     PRIMARY KEY,

    -- Игра, которой посвящена сессия
    game_id       BIGINT        NOT NULL,

    -- Организатор сессии (администратор клуба)
    organizer_id  BIGINT        NOT NULL,

    -- Дата и время проведения
    session_date  TIMESTAMP     NOT NULL,

    -- Максимальное число участников
    max_players   INTEGER       NOT NULL CHECK (max_players > 0),

    -- Формат проведения: FALSE - в клубе, TRUE - онлайн в Discord
    online        BOOLEAN       NOT NULL DEFAULT FALSE,

    -- Ссылка-приглашение в Discord (для онлайн-сессий)
    discord_link  VARCHAR(255),

    -- Статус: SCHEDULED (идёт набор), COMPLETED (завершена), CANCELLED (отменена)
    status        VARCHAR(20)   NOT NULL DEFAULT 'SCHEDULED',

    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_session_game FOREIGN KEY (game_id)
        REFERENCES board_games (id) ON DELETE CASCADE,

    CONSTRAINT fk_session_organizer FOREIGN KEY (organizer_id)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_sessions_game_id  ON game_sessions (game_id);
CREATE INDEX idx_sessions_organizer ON game_sessions (organizer_id);
CREATE INDEX idx_sessions_date     ON game_sessions (session_date);

COMMENT ON TABLE  game_sessions IS 'Игровые сессии: конкретные мероприятия клуба';
COMMENT ON COLUMN game_sessions.status IS 'Статус: SCHEDULED, COMPLETED, CANCELLED';
COMMENT ON COLUMN game_sessions.online IS 'TRUE - онлайн-сессия в Discord';

-- ====================================================================
-- Таблица session_participants - запись игроков на сессии
-- ====================================================================
CREATE TABLE session_participants (
    session_id  BIGINT      NOT NULL,
    user_id     BIGINT      NOT NULL,

    PRIMARY KEY (session_id, user_id),

    CONSTRAINT fk_participant_session FOREIGN KEY (session_id)
        REFERENCES game_sessions (id) ON DELETE CASCADE,

    CONSTRAINT fk_participant_user FOREIGN KEY (user_id)
        REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_participants_user ON session_participants (user_id);

COMMENT ON TABLE session_participants IS 'Записи игроков на игровые сессии';
