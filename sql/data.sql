-- ====================================================================
-- Начальные данные для БД "Клуб настольных игр"
-- Выполняется вручную после schema.sql:
--   psql -U postgres -d board_games_club -f sql/data.sql
-- ====================================================================

SET client_encoding = 'UTF8';

-- Пароли хэшированы алгоритмом BCrypt (стоимость 10).
--   admin    / пароль "admin123"
--   player1  / пароль "player123"
--   player2  / пароль "player123"
-- Хэши можно перегенерировать утилитой BCryptPasswordEncoder в приложении.
INSERT INTO users (username, password, role, full_name) VALUES
    ('admin',   '$2a$10$MQcEkGngzEXy3IlR4bEHA.kEg7Id3SvkXCPZx8CbbjUf3yv1y8Roe', 'ADMIN',  'Администратор клуба'),
    ('player1', '$2a$10$sOS7l70TlNjA.p2MmPZmBu7EjK1KGbkRiH3Q9C1euOO1DokcjWFNS', 'PLAYER', 'Иванов Иван Иванович'),
    ('player2', '$2a$10$sOS7l70TlNjA.p2MmPZmBu7EjK1KGbkRiH3Q9C1euOO1DokcjWFNS', 'PLAYER', 'Петров Пётр Петрович')
ON CONFLICT (username) DO NOTHING;

-- Каталог настольных игр (реальные популярные игры).
-- Блок выполняется только на пустой таблице, поэтому повторный запуск
-- data.sql не создаёт дубликаты.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM board_games) THEN
        INSERT INTO board_games (title, publisher, min_players, max_players, play_time, status) VALUES
            ('Каркассон',            'Hans im Glück',      2, 5,  45,  'AVAILABLE'),
            ('Колонизаторы',         'Kosmos',             3, 4,  90,  'AVAILABLE'),
            ('Билет на поезд',       'Days of Wonder',     2, 5,  60,  'AVAILABLE'),
            ('Агрикола',             'Lookout Games',      1, 5,  120, 'AVAILABLE'),
            ('Пандемия',             'Z-Man Games',        2, 4,  45,  'AVAILABLE'),
            ('7 Чудес',              'Repos Production',   3, 7,  30,  'AVAILABLE'),
            ('Азул',                 'Plan B Games',       2, 4,  40,  'AVAILABLE'),
            ('Catan Junior',         'Kosmos',             2, 4,  30,  'AVAILABLE'),
            ('Терраформирование Марса','FryxGames',         1, 5,  120, 'MAINTENANCE'),
            ('Кодовые имена',        'Czech Games Edition',2, 8,  15,  'AVAILABLE'),
            ('Диксит',               'Libellud',           3, 6,  30,  'AVAILABLE'),
            ('Экивоки',              'GaGa Games',         2, 8,  30,  'AVAILABLE');
    END IF;
END $$;

-- Игровые сессии (для демонстрации статистики топ-5 популярных игр).
-- Связи ищутся по названию игры и логину, а не по жёстко заданным id.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM game_sessions) THEN
        INSERT INTO game_sessions (game_id, user_id, session_date, status)
        SELECT g.id, u.id, v.dt::timestamp, v.st
        FROM (VALUES
            ('Каркассон',      'player1', CURRENT_TIMESTAMP + INTERVAL '1 day',  'SCHEDULED'),
            ('Каркассон',      'player2', CURRENT_TIMESTAMP + INTERVAL '2 days', 'SCHEDULED'),
            ('Каркассон',      'player1', CURRENT_TIMESTAMP - INTERVAL '5 days', 'COMPLETED'),
            ('Колонизаторы',   'player2', CURRENT_TIMESTAMP + INTERVAL '3 days', 'SCHEDULED'),
            ('Колонизаторы',   'player1', CURRENT_TIMESTAMP - INTERVAL '7 days', 'COMPLETED'),
            ('Билет на поезд', 'player2', CURRENT_TIMESTAMP + INTERVAL '4 days', 'SCHEDULED'),
            ('Билет на поезд', 'player1', CURRENT_TIMESTAMP + INTERVAL '5 days', 'SCHEDULED'),
            ('Билет на поезд', 'player2', CURRENT_TIMESTAMP - INTERVAL '3 days', 'COMPLETED'),
            ('Пандемия',       'player1', CURRENT_TIMESTAMP + INTERVAL '6 days', 'SCHEDULED'),
            ('7 Чудес',        'player2', CURRENT_TIMESTAMP - INTERVAL '2 days', 'COMPLETED'),
            ('Азул',           'player1', CURRENT_TIMESTAMP + INTERVAL '7 days', 'SCHEDULED'),
            ('Кодовые имена',  'player2', CURRENT_TIMESTAMP + INTERVAL '1 day',  'SCHEDULED')
        ) AS v(title, username, dt, st)
        JOIN board_games g ON g.title = v.title
        JOIN users u ON u.username = v.username;
    END IF;
END $$;
