package ru.fa.boardgames.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.entity.User;
import ru.fa.boardgames.entity.enums.GameStatus;
import ru.fa.boardgames.entity.enums.Role;
import ru.fa.boardgames.entity.enums.SessionStatus;
import ru.fa.boardgames.repository.BoardGameRepository;
import ru.fa.boardgames.repository.GameSessionRepository;
import ru.fa.boardgames.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Заполнение БД демонстрационными данными для профиля {@code h2}
 * (локальный запуск без PostgreSQL).
 *
 * <p>В основной конфигурации (PostgreSQL) данные загружаются из
 * {@code sql/data.sql}; этот бин активируется только при
 * {@code --spring.profiles.active=h2} и повторяет тот же набор данных
 * через JPA-репозитории.</p>
 *
 * <p>Пароли хэшируются {@link PasswordEncoder} (BCrypt) — в БД хранятся
 * только хэши, как и в PostgreSQL-версии.</p>
 */
@Configuration
@Profile("h2")
public class DataSeeder {

    @Bean
    public CommandLineRunner seedData(UserRepository users,
                                      BoardGameRepository games,
                                      GameSessionRepository sessions,
                                      PasswordEncoder encoder) {
        return args -> {
            if (users.count() > 0) {
                return; // данные уже загружены
            }

            // --- Пользователи (роли ADMIN / PLAYER) ---
            User admin   = users.save(new User("admin",   encoder.encode("admin123"),  Role.ADMIN,  "Администратор клуба"));
            User player1 = users.save(new User("player1", encoder.encode("player123"), Role.PLAYER, "Иванов Иван Иванович"));
            User player2 = users.save(new User("player2", encoder.encode("player123"), Role.PLAYER, "Петров Пётр Петрович"));

            // --- Каталог настольных игр (12 игр) ---
            List<BoardGame> g = games.saveAll(List.of(
                    new BoardGame("Каркассон",             "Hans im Glück",       2, 5, 45,  GameStatus.AVAILABLE),
                    new BoardGame("Колонизаторы",          "Kosmos",              3, 4, 90,  GameStatus.AVAILABLE),
                    new BoardGame("Билет на поезд",        "Days of Wonder",      2, 5, 60,  GameStatus.AVAILABLE),
                    new BoardGame("Агрикола",              "Lookout Games",       1, 5, 120, GameStatus.AVAILABLE),
                    new BoardGame("Пандемия",              "Z-Man Games",         2, 4, 45,  GameStatus.AVAILABLE),
                    new BoardGame("7 Чудес",               "Repos Production",    3, 7, 30,  GameStatus.AVAILABLE),
                    new BoardGame("Азул",                  "Plan B Games",        2, 4, 40,  GameStatus.AVAILABLE),
                    new BoardGame("Catan Junior",          "Kosmos",              2, 4, 30,  GameStatus.AVAILABLE),
                    new BoardGame("Терраформирование Марса", "FryxGames",          1, 5, 120, GameStatus.MAINTENANCE),
                    new BoardGame("Кодовые имена",         "Czech Games Edition", 2, 8, 15,  GameStatus.AVAILABLE),
                    new BoardGame("Диксит",                "Libellud",            3, 6, 30,  GameStatus.AVAILABLE),
                    new BoardGame("Экивоки",               "GaGa Games",          2, 8, 30,  GameStatus.AVAILABLE)
            ));

            // --- Игровые сессии (для демонстрации статистики топ-5) ---
            LocalDateTime now = LocalDateTime.now();
            sessions.saveAll(List.of(
                    new GameSession(g.get(0), player1, now.plusDays(1),  SessionStatus.SCHEDULED),
                    new GameSession(g.get(0), player2, now.plusDays(2),  SessionStatus.SCHEDULED),
                    new GameSession(g.get(0), player1, now.minusDays(5), SessionStatus.COMPLETED),
                    new GameSession(g.get(1), player2, now.plusDays(3),  SessionStatus.SCHEDULED),
                    new GameSession(g.get(1), player1, now.minusDays(7), SessionStatus.COMPLETED),
                    new GameSession(g.get(2), player2, now.plusDays(4),  SessionStatus.SCHEDULED),
                    new GameSession(g.get(2), player1, now.plusDays(5),  SessionStatus.SCHEDULED),
                    new GameSession(g.get(2), player2, now.minusDays(3), SessionStatus.COMPLETED),
                    new GameSession(g.get(4), player1, now.plusDays(6),  SessionStatus.SCHEDULED),
                    new GameSession(g.get(5), player2, now.minusDays(2), SessionStatus.COMPLETED),
                    new GameSession(g.get(6), player1, now.plusDays(7),  SessionStatus.SCHEDULED),
                    new GameSession(g.get(9), player2, now.plusDays(1),  SessionStatus.SCHEDULED)
            ));
        };
    }
}
