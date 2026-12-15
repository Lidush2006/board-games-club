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
INSERT INTO users (username, password, role, full_name) VALUES
    ('admin',   '$2a$10$MQcEkGngzEXy3IlR4bEHA.kEg7Id3SvkXCPZx8CbbjUf3yv1y8Roe', 'ADMIN',  'Администратор клуба'),
    ('player1', '$2a$10$sOS7l70TlNjA.p2MmPZmBu7EjK1KGbkRiH3Q9C1euOO1DokcjWFNS', 'PLAYER', 'Иванов Иван Иванович'),
    ('player2', '$2a$10$sOS7l70TlNjA.p2MmPZmBu7EjK1KGbkRiH3Q9C1euOO1DokcjWFNS', 'PLAYER', 'Петров Пётр Петрович')
ON CONFLICT (username) DO NOTHING;

-- Каталог известных настольных игр.
-- Блок выполняется только на пустой таблице, поэтому повторный запуск
-- data.sql не создаёт дубликаты.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM board_games) THEN
        INSERT INTO board_games (title, publisher, min_players, max_players, play_time, status) VALUES
            ('Каркассон',               'Hans im Glück',        2, 5,  45,  'AVAILABLE'),
            ('Колонизаторы',            'Kosmos',               3, 4,  90,  'AVAILABLE'),
            ('Билет на поезд',          'Days of Wonder',       2, 5,  60,  'AVAILABLE'),
            ('Пандемия',                'Z-Man Games',          2, 4,  45,  'AVAILABLE'),
            ('7 Чудес',                 'Repos Production',     3, 7,  30,  'AVAILABLE'),
            ('Азул',                    'Plan B Games',         2, 4,  40,  'AVAILABLE'),
            ('Кодовые имена',           'Czech Games Edition',  2, 8,  15,  'AVAILABLE'),
            ('Диксит',                  'Libellud',             3, 6,  30,  'AVAILABLE'),
            ('Сплэндор',                'Space Cowboys',        2, 4,  30,  'AVAILABLE'),
            ('Манчкин',                 'Steve Jackson Games',  3, 6,  60,  'AVAILABLE'),
            ('Монополия',               'Hasbro',               2, 6,  120, 'AVAILABLE'),
            ('Терраформирование Марса', 'FryxGames',            1, 5,  120, 'MAINTENANCE');
    END IF;
END $$;

-- Игровые сессии: 8 предстоящих и 7 прошедших (для статистики).
-- Онлайн-сессии содержат ссылку на Discord.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM game_sessions) THEN
        INSERT INTO game_sessions
            (game_id, organizer_id, session_date, max_players, online, discord_link, status)
        SELECT g.id,
               (SELECT id FROM users WHERE username = 'admin'),
               v.session_date, v.max_players, v.online, v.discord_link, v.status
        FROM (VALUES
            ('Каркассон',               (CURRENT_DATE + 1  + TIME '18:30'), 5, FALSE, NULL,                        'SCHEDULED'),
            ('Колонизаторы',            (CURRENT_DATE + 2  + TIME '19:00'), 4, FALSE, NULL,                        'SCHEDULED'),
            ('Билет на поезд',          (CURRENT_DATE + 3  + TIME '18:00'), 5, TRUE,  'https://discord.gg/boardgames', 'SCHEDULED'),
            ('Пандемия',                (CURRENT_DATE + 4  + TIME '20:00'), 4, TRUE,  'https://discord.gg/boardgames', 'SCHEDULED'),
            ('7 Чудес',                 (CURRENT_DATE + 5  + TIME '17:00'), 7, FALSE, NULL,                        'SCHEDULED'),
            ('Кодовые имена',           (CURRENT_DATE + 6  + TIME '19:30'), 8, TRUE,  'https://discord.gg/boardgames', 'SCHEDULED'),
            ('Азул',                    (CURRENT_DATE + 7  + TIME '18:00'), 4, FALSE, NULL,                        'SCHEDULED'),
            ('Диксит',                  (CURRENT_DATE + 8  + TIME '19:00'), 6, FALSE, NULL,                        'SCHEDULED'),

            ('Каркассон',               (CURRENT_DATE - 3  + TIME '18:00'), 5, FALSE, NULL, 'COMPLETED'),
            ('Каркассон',               (CURRENT_DATE - 10 + TIME '18:00'), 5, FALSE, NULL, 'COMPLETED'),
            ('Колонизаторы',            (CURRENT_DATE - 5  + TIME '19:00'), 4, FALSE, NULL, 'COMPLETED'),
            ('Колонизаторы',            (CURRENT_DATE - 12 + TIME '19:00'), 4, FALSE, NULL, 'COMPLETED'),
            ('Билет на поезд',          (CURRENT_DATE - 2  + TIME '18:00'), 5, FALSE, NULL, 'COMPLETED'),
            ('7 Чудес',                 (CURRENT_DATE - 7  + TIME '17:00'), 7, FALSE, NULL, 'COMPLETED'),
            ('Азул',                    (CURRENT_DATE - 4  + TIME '18:00'), 4, FALSE, NULL, 'COMPLETED')
        ) AS v(title, session_date, max_players, online, discord_link, status)
        JOIN board_games g ON g.title = v.title;
    END IF;
END $$;

-- Записи игроков на сессии.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM session_participants) THEN
        INSERT INTO session_participants (session_id, user_id)
        SELECT s.id, u.id
        FROM game_sessions s
        JOIN board_games g ON g.id = s.game_id
        JOIN (VALUES
            ('Каркассон',     'player1'),
            ('Каркассон',     'player2'),
            ('Колонизаторы',  'player1'),
            ('Колонизаторы',  'player2'),
            ('Билет на поезд','player2'),
            ('Пандемия',      'player1'),
            ('7 Чудес',       'player1'),
            ('Кодовые имена', 'player2'),
            ('Диксит',        'player1'),
            ('Диксит',        'player2')
        ) AS m(title, username) ON m.title = g.title
        JOIN users u ON u.username = m.username
        ON CONFLICT (session_id, user_id) DO NOTHING;
    END IF;
END $$;
