package ru.fa.boardgames.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
 * Отвечает за:
 *   - создание сессии администратором;
 *   - запись игрока на сессию и отмену записи;
 *   - отмену всей сессии и удаление;
 *   - автоматическое завершение прошедших сессий.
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
     * Создание новой сессии администратором.
     *
     * Проверяется, что игра доступна, дата в будущем, число мест соответствует
     * возможностям игры, а для онлайн-сессии указана ссылка на Discord.
     */
    @Transactional
    public GameSession create(GameSessionDto dto, Long organizerId) {
        BoardGame game = boardGameService.findById(dto.getGameId());
        User organizer = userService.findById(organizerId);

        if (dto.getSessionDate() == null || dto.getSessionDate().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Дата сессии должна быть в будущем");
        }
        if (game.getStatus() != GameStatus.AVAILABLE) {
            throw new BusinessException(
                    "Игра «" + game.getTitle() + "» сейчас недоступна для проведения сессий");
        }

        int maxPlayers = dto.getMaxPlayers() != null ? dto.getMaxPlayers() : game.getMaxPlayers();
        if (maxPlayers < game.getMinPlayers()) {
            throw new BusinessException(
                    "Для игры «" + game.getTitle() + "» нужно минимум "
                            + game.getMinPlayers() + " игроков");
        }
        if (maxPlayers > game.getMaxPlayers()) {
            throw new BusinessException(
                    "Для игры «" + game.getTitle() + "» максимум "
                            + game.getMaxPlayers() + " игроков");
        }

        String discordLink = dto.getDiscordLink() != null ? dto.getDiscordLink().trim() : null;
        if (dto.isOnline() && (discordLink == null || discordLink.isBlank())) {
            throw new BusinessException("Для онлайн-сессии укажите ссылку на Discord");
        }
        if (discordLink != null && discordLink.isBlank()) {
            discordLink = null;
        }

        GameSession session = new GameSession(
                game, organizer, dto.getSessionDate(), maxPlayers,
                dto.isOnline(), discordLink, SessionStatus.SCHEDULED);
        return sessionRepository.save(session);
    }

    /**
     * Запись игрока на сессию.
     *
     * Проверки: сессия существует и ещё предстоит, есть свободные места,
     * игра доступна, игрок ещё не записан.
     */
    @Transactional
    public void join(Long sessionId, Long userId) {
        GameSession session = findById(sessionId);
        User user = userService.findById(userId);

        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new BusinessException("Запись на эту сессию закрыта");
        }
        if (session.getSessionDate() == null || session.getSessionDate().isBefore(LocalDateTime.now())) {
            throw new BusinessException("Сессия уже началась или прошла");
        }
        if (session.getGame().getStatus() != GameStatus.AVAILABLE) {
            throw new BusinessException(
                    "Игра «" + session.getGame().getTitle() + "» сейчас недоступна");
        }
        if (session.isParticipant(userId)) {
            throw new BusinessException("Вы уже записаны на эту сессию");
        }
        if (session.isFull()) {
            throw new BusinessException("Свободных мест на этой сессии больше нет");
        }

        session.getParticipants().add(user);
        sessionRepository.save(session);
    }

    /**
     * Отмена записи игрока на сессию. Завершённые сессии менять нельзя.
     */
    @Transactional
    public void leave(Long sessionId, Long userId) {
        GameSession session = findById(sessionId);
        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new BusinessException("Запись на эту сессию уже закрыта");
        }

        boolean removed = session.getParticipants().removeIf(u -> u.getId().equals(userId));
        if (!removed) {
            throw new BusinessException("Вы не записаны на эту сессию");
        }
        sessionRepository.save(session);
    }

    /**
     * Отмена сессии администратором. Участники остаются в истории,
     * но запись закрывается.
     */
    @Transactional
    public void cancel(Long sessionId) {
        GameSession session = findById(sessionId);
        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new BusinessException("Отменить можно только запланированную сессию");
        }
        session.setStatus(SessionStatus.CANCELLED);
        sessionRepository.save(session);
    }

    /**
     * Удаление сессии администратором.
     */
    @Transactional
    public void delete(Long sessionId) {
        if (!sessionRepository.existsById(sessionId)) {
            throw new ResourceNotFoundException("Сессия", sessionId);
        }
        sessionRepository.deleteById(sessionId);
    }

    /**
     * Сессия по id.
     */
    @Transactional(readOnly = true)
    public GameSession findById(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Сессия", id));
    }

    /**
     * Открытые предстоящие сессии (ближайшие - первыми).
     */
    @Transactional(readOnly = true)
    public List<GameSession> findOpen() {
        return sessionRepository.findByStatusAndSessionDateAfterOrderBySessionDateAsc(
                SessionStatus.SCHEDULED, LocalDateTime.now());
    }

    /**
     * Сессии, на которые записан пользователь.
     */
    @Transactional(readOnly = true)
    public List<GameSession> findByParticipant(Long userId) {
        return sessionRepository.findByParticipantId(userId);
    }

    /**
     * Все сессии (для администратора), новые - первыми.
     */
    @Transactional(readOnly = true)
    public List<GameSession> findAllSorted() {
        return sessionRepository.findAllByOrderBySessionDateDesc();
    }

    /**
     * Подсчёт числа сессий - для статистики.
     */
    @Transactional(readOnly = true)
    public long count() {
        return sessionRepository.count();
    }

    /**
     * Плановое задание: раз в минуту переводит прошедшие запланированные сессии
     * в статус COMPLETED. Фактическая явка не фиксируется, поэтому сессия
     * считается состоявшейся, если её время уже прошло.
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
