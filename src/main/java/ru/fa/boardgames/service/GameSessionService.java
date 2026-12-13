package ru.fa.boardgames.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import ru.fa.boardgames.dto.GameSessionDto;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.entity.User;
import ru.fa.boardgames.entity.enums.GameStatus;
import ru.fa.boardgames.entity.enums.SessionStatus;
import ru.fa.boardgames.exception.BusinessException;
import ru.fa.boardgames.exception.ResourceNotFoundException;
import ru.fa.boardgames.repository.GameSessionRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Сервисный слой для игровых сессий.
 *
 * Реализует запись игрока на сессию, просмотр сессий и отмену.
 * Зависит от BoardGameService и UserService — связи по id разрешаются через них
 * (поэтому сервисы не загружают User/BoardGame напрямую из репозиториев, что
 * предотвращает дублирование логики и упрощает тестирование).
 */
@Service
public class GameSessionService {

    private final GameSessionRepository sessionRepository;
    private final BoardGameService boardGameService;
    private final UserService userService;

    public GameSessionService(GameSessionRepository sessionRepository,
                              BoardGameService boardGameService,
                              UserService userService) {
        this.sessionRepository = sessionRepository;
        this.boardGameService = boardGameService;
        this.userService = userService;
    }

    /**
     * Запись игрока на игровую сессию.
     *
     * Шаги:
     *   1. Найти игру по id (если не существует — ResourceNotFoundException).
     *   2. Найти пользователя по id (контроллер получает его из аутентифицированного principal).
     *   3. Проверить, что дата сессии в будущем (дублирует @Future, но на уровне сервиса).
     *   4. Создать и сохранить сессию со статусом SCHEDULED.
     *
     * @param dto    данные формы (gameId, sessionDate)
     * @param userId идентификатор игрока (из аутентифицированного пользователя)
     * @return сохранённая сессия
     */
    @Transactional
    public GameSession signUp(GameSessionDto dto, Long userId) {
        BoardGame game = boardGameService.findById(dto.getGameId());
        User user = userService.findById(userId);

        if (dto.getSessionDate() == null || dto.getSessionDate().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Дата сессии должна быть в будущем");
        }

        // Записаться можно только на игру, доступную в каталоге
        if (game.getStatus() != GameStatus.AVAILABLE) {
            throw new BusinessException(
                    "Игра «" + game.getTitle() + "» сейчас недоступна для записи");
        }

        GameSession session = new GameSession();
        session.setGame(game);
        session.setUser(user);
        session.setSessionDate(dto.getSessionDate());
        session.setStatus(SessionStatus.SCHEDULED);

        return sessionRepository.save(session);
    }

    /**
     * Все сессии (для администратора).
     */
    @Transactional(readOnly = true)
    public List<GameSession> findAll() {
        return sessionRepository.findAll();
    }

    /**
     * Сессии конкретного пользователя.
     */
    @Transactional(readOnly = true)
    public List<GameSession> findByUser(Long userId) {
        return sessionRepository.findByUserIdOrderBySessionDateAsc(userId);
    }

    /**
     * Отмена сессии игроком. Проверяется, что сессия принадлежит пользователю:
     * игрок может отменять только свои сессии.
     *
     * @param sessionId id сессии
     * @param userId    id текущего пользователя
     */
    @Transactional
    public void cancelByUser(Long sessionId, Long userId) {
        GameSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Сессия", sessionId));

        if (!session.getUser().getId().equals(userId)) {
            throw new BusinessException("Нельзя отменить чужую сессию");
        }
        session.setStatus(SessionStatus.CANCELLED);
        sessionRepository.save(session);
    }

    /**
     * Удаление сессии администратором (любой сессии).
     */
    @Transactional
    public void delete(Long sessionId) {
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Сессия", sessionId);
        }
        sessionRepository.deleteById(sessionId);
    }

    /**
     * Подсчёт числа сессий — для статистики.
     */
    @Transactional(readOnly = true)
    public long count() {
        return sessionRepository.count();
    }

    /**
     * Плановое задание: раз в минуту переводит прошедшие запланированные сессии
     * в статус COMPLETED. Фактическая явка посетителей не фиксируется, поэтому
     * сессия считается состоявшейся, если её время уже прошло.
     */
    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void completePastSessions() {
        List<GameSession> past = sessionRepository
                .findByStatusAndSessionDateBefore(SessionStatus.SCHEDULED, LocalDateTime.now());
        if (past.isEmpty()) {
            return;
        }
        past.forEach(s -> s.setStatus(SessionStatus.COMPLETED));
        sessionRepository.saveAll(past);
    }
}
