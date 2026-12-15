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
 * <p>Пароли хэшируются {@link PasswordEncoder} (BCrypt) - в БД хранятся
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

            // --- Каталог известных настольных игр (12 игр) ---
            List<BoardGame> g = games.saveAll(List.of(
                    new BoardGame("Каркассон",               "Hans im Glück",        2, 5,  45,  GameStatus.AVAILABLE),
                    new BoardGame("Колонизаторы",            "Kosmos",               3, 4,  90,  GameStatus.AVAILABLE),
                    new BoardGame("Билет на поезд",          "Days of Wonder",       2, 5,  60,  GameStatus.AVAILABLE),
                    new BoardGame("Пандемия",                "Z-Man Games",          2, 4,  45,  GameStatus.AVAILABLE),
                    new BoardGame("7 Чудес",                 "Repos Production",     3, 7,  30,  GameStatus.AVAILABLE),
                    new BoardGame("Азул",                    "Plan B Games",         2, 4,  40,  GameStatus.AVAILABLE),
                    new BoardGame("Кодовые имена",           "Czech Games Edition",  2, 8,  15,  GameStatus.AVAILABLE),
                    new BoardGame("Диксит",                  "Libellud",             3, 6,  30,  GameStatus.AVAILABLE),
                    new BoardGame("Сплэндор",                "Space Cowboys",        2, 4,  30,  GameStatus.AVAILABLE),
                    new BoardGame("Манчкин",                 "Steve Jackson Games",  3, 6,  60,  GameStatus.AVAILABLE),
                    new BoardGame("Монополия",               "Hasbro",               2, 6,  120, GameStatus.AVAILABLE),
                    new BoardGame("Терраформирование Марса", "FryxGames",            1, 5,  120, GameStatus.MAINTENANCE)
            ));

            LocalDateTime now = LocalDateTime.now();

            // --- Предстоящие сессии: часть в клубе, часть онлайн в Discord ---
            GameSession carcassonne = session(g.get(0), admin, at(now, 1, 18, 30), 5, false, null);
            carcassonne.getParticipants().add(player1);
            carcassonne.getParticipants().add(player2);

            GameSession catan = session(g.get(1), admin, at(now, 2, 19, 0), 4, false, null);
            catan.getParticipants().add(player1);

            GameSession ticket = session(g.get(2), admin, at(now, 3, 18, 0), 5, true,
                    "https://discord.gg/boardgames");
            ticket.getParticipants().add(player2);

            GameSession pandemic = session(g.get(3), admin, at(now, 4, 20, 0), 4, true,
                    "https://discord.gg/boardgames");
            pandemic.getParticipants().add(player1);

            GameSession sevenWonders = session(g.get(4), admin, at(now, 5, 17, 0), 7, false, null);
            sevenWonders.getParticipants().add(player1);

            GameSession codenames = session(g.get(6), admin, at(now, 6, 19, 30), 8, true,
                    "https://discord.gg/boardgames");
            codenames.getParticipants().add(player2);

            // Свободная сессия без участников - чтобы было видно кнопку "Записаться"
            GameSession azul = session(g.get(5), admin, at(now, 7, 18, 0), 4, false, null);

            GameSession dixit = session(g.get(7), admin, at(now, 8, 19, 0), 6, false, null);
            dixit.getParticipants().add(player1);
            dixit.getParticipants().add(player2);

            // --- Прошедшие сессии: нужны для статистики топ-5 ---
            GameSession carcassonnePast1 = session(g.get(0), admin, at(now, -3, 18, 0), 5, false, null);
            carcassonnePast1.setStatus(SessionStatus.COMPLETED);
            carcassonnePast1.getParticipants().add(player1);
            carcassonnePast1.getParticipants().add(player2);

            GameSession carcassonnePast2 = session(g.get(0), admin, at(now, -10, 18, 0), 5, false, null);
            carcassonnePast2.setStatus(SessionStatus.COMPLETED);
            carcassonnePast2.getParticipants().add(player2);

            GameSession catanPast1 = session(g.get(1), admin, at(now, -5, 19, 0), 4, false, null);
            catanPast1.setStatus(SessionStatus.COMPLETED);
            catanPast1.getParticipants().add(player1);
            catanPast1.getParticipants().add(player2);

            GameSession catanPast2 = session(g.get(1), admin, at(now, -12, 19, 0), 4, false, null);
            catanPast2.setStatus(SessionStatus.COMPLETED);
            catanPast2.getParticipants().add(player2);

            GameSession ticketPast = session(g.get(2), admin, at(now, -2, 18, 0), 5, false, null);
            ticketPast.setStatus(SessionStatus.COMPLETED);
            ticketPast.getParticipants().add(player1);
            ticketPast.getParticipants().add(player2);

            GameSession sevenWondersPast = session(g.get(4), admin, at(now, -7, 17, 0), 7, false, null);
            sevenWondersPast.setStatus(SessionStatus.COMPLETED);
            sevenWondersPast.getParticipants().add(player1);

            GameSession azulPast = session(g.get(5), admin, at(now, -4, 18, 0), 4, false, null);
            azulPast.setStatus(SessionStatus.COMPLETED);
            azulPast.getParticipants().add(player1);

            sessions.saveAll(List.of(
                    carcassonne, catan, ticket, pandemic, sevenWonders, codenames, azul, dixit,
                    carcassonnePast1, carcassonnePast2, catanPast1, catanPast2,
                    ticketPast, sevenWondersPast, azulPast
            ));
        };
    }

    private static GameSession session(BoardGame game, User organizer, LocalDateTime date,
                                       int maxPlayers, boolean online, String discordLink) {
        return new GameSession(game, organizer, date, maxPlayers, online,
                discordLink, SessionStatus.SCHEDULED);
    }

    private static LocalDateTime at(LocalDateTime base, int days, int hour, int minute) {
        return base.plusDays(days).withHour(hour).withMinute(minute).withSecond(0).withNano(0);
    }
}
