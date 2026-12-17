package ru.fa.boardgames.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.fa.boardgames.dto.GameSessionDto;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.GameSession;
import ru.fa.boardgames.entity.User;
import ru.fa.boardgames.entity.enums.GameStatus;
import ru.fa.boardgames.entity.enums.Role;
import ru.fa.boardgames.entity.enums.SessionStatus;
import ru.fa.boardgames.exception.BusinessException;
import ru.fa.boardgames.repository.GameSessionRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Модульные тесты бизнес-логики игровых сессий.
 *
 * Проверяются правила, которые важны для предметной области:
 * создание сессии, запись и отмена записи, лимит мест,
 * запрет повторной записи и автоматическое завершение.
 */
@ExtendWith(MockitoExtension.class)
class GameSessionServiceTest {

    @Mock
    private GameSessionRepository sessionRepository;

    @Mock
    private BoardGameService boardGameService;

    @Mock
    private UserService userService;

    @InjectMocks
    private GameSessionService service;

    private BoardGame game;
    private User admin;
    private User player;
    private User otherPlayer;

    @BeforeEach
    void setUp() {
        game = new BoardGame("Каркассон", "Hans im Glück", 2, 5, 45, GameStatus.AVAILABLE);
        game.setId(1L);

        admin = new User("admin", "hash", Role.ADMIN, "Администратор клуба");
        admin.setId(1L);

        player = new User("player1", "hash", Role.PLAYER, "Иванов Иван Иванович");
        player.setId(2L);

        otherPlayer = new User("player2", "hash", Role.PLAYER, "Петров Пётр Петрович");
        otherPlayer.setId(3L);
    }

    private GameSession session(int maxPlayers, SessionStatus status, LocalDateTime date) {
        GameSession session = new GameSession(game, admin, date, maxPlayers,
                false, null, status);
        session.setId(10L);
        return session;
    }

    private GameSessionDto dto(LocalDateTime date, int maxPlayers) {
        GameSessionDto dto = new GameSessionDto();
        dto.setGameId(1L);
        dto.setSessionDate(date);
        dto.setMaxPlayers(maxPlayers);
        return dto;
    }

    // ==================== Создание сессии ====================

    @Test
    @DisplayName("Создание сессии: корректные данные сохраняются")
    void createSavesValidSession() {
        LocalDateTime date = LocalDateTime.now().plusDays(2).withNano(0);
        when(boardGameService.findById(1L)).thenReturn(game);
        when(userService.findById(1L)).thenReturn(admin);
        when(sessionRepository.save(any(GameSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GameSession result = service.create(dto(date, 4), 1L);

        assertEquals(SessionStatus.SCHEDULED, result.getStatus());
        assertEquals(4, result.getMaxPlayers().intValue());
        assertEquals(game, result.getGame());
        assertEquals(admin, result.getOrganizer());
        assertEquals(date, result.getSessionDate());
        assertFalse(result.isOnline());
        verify(sessionRepository).save(result);
    }

    @Test
    @DisplayName("Создание сессии: прошедшая дата отклоняется")
    void createRejectsPastDate() {
        when(boardGameService.findById(1L)).thenReturn(game);
        when(userService.findById(1L)).thenReturn(admin);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(dto(LocalDateTime.now().minusDays(1), 4), 1L));

        assertEquals("Дата сессии должна быть в будущем", ex.getMessage());
        verify(sessionRepository, never()).save(any(GameSession.class));
    }

    @Test
    @DisplayName("Создание сессии: недоступная игра отклоняется")
    void createRejectsUnavailableGame() {
        game.setStatus(GameStatus.MAINTENANCE);
        when(boardGameService.findById(1L)).thenReturn(game);
        when(userService.findById(1L)).thenReturn(admin);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(dto(LocalDateTime.now().plusDays(1), 4), 1L));

        assertTrue(ex.getMessage().contains("недоступна для проведения сессий"));
    }

    @Test
    @DisplayName("Создание сессии: мест меньше минимума игры")
    void createRejectsTooFewPlayers() {
        when(boardGameService.findById(1L)).thenReturn(game);
        when(userService.findById(1L)).thenReturn(admin);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(dto(LocalDateTime.now().plusDays(1), 1), 1L));

        assertTrue(ex.getMessage().contains("минимум 2"));
    }

    @Test
    @DisplayName("Создание сессии: мест больше максимума игры")
    void createRejectsTooManyPlayers() {
        when(boardGameService.findById(1L)).thenReturn(game);
        when(userService.findById(1L)).thenReturn(admin);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(dto(LocalDateTime.now().plusDays(1), 6), 1L));

        assertTrue(ex.getMessage().contains("максимум 5"));
    }

    @Test
    @DisplayName("Создание онлайн-сессии: ссылка Discord обязательна")
    void createRejectsOnlineWithoutDiscordLink() {
        when(boardGameService.findById(1L)).thenReturn(game);
        when(userService.findById(1L)).thenReturn(admin);
        GameSessionDto dto = dto(LocalDateTime.now().plusDays(1), 4);
        dto.setOnline(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.create(dto, 1L));

        assertEquals("Для онлайн-сессии укажите ссылку на Discord", ex.getMessage());
    }

    @Test
    @DisplayName("Создание онлайн-сессии: ссылка Discord сохраняется без пробелов")
    void createTrimsDiscordLink() {
        when(boardGameService.findById(1L)).thenReturn(game);
        when(userService.findById(1L)).thenReturn(admin);
        when(sessionRepository.save(any(GameSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        GameSessionDto dto = dto(LocalDateTime.now().plusDays(1), 4);
        dto.setOnline(true);
        dto.setDiscordLink("  https://discord.gg/boardgames  ");

        GameSession result = service.create(dto, 1L);

        assertTrue(result.isOnline());
        assertEquals("https://discord.gg/boardgames", result.getDiscordLink());
    }

    // ==================== Запись на сессию ====================

    @Test
    @DisplayName("Запись: игрок добавляется в список участников")
    void joinAddsParticipant() {
        GameSession session = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().plusDays(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(userService.findById(2L)).thenReturn(player);

        service.join(10L, 2L);

        assertTrue(session.isParticipant(2L));
        assertEquals(1, session.getParticipantsCount());
        verify(sessionRepository).save(session);
    }

    @Test
    @DisplayName("Запись: на отменённую сессию записаться нельзя")
    void joinRejectsCancelledSession() {
        GameSession session = session(4, SessionStatus.CANCELLED,
                LocalDateTime.now().plusDays(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(userService.findById(2L)).thenReturn(player);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.join(10L, 2L));

        assertEquals("Запись на эту сессию закрыта", ex.getMessage());
    }

    @Test
    @DisplayName("Запись: на прошедшую сессию записаться нельзя")
    void joinRejectsPastSession() {
        GameSession session = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().minusHours(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(userService.findById(2L)).thenReturn(player);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.join(10L, 2L));

        assertEquals("Сессия уже началась или прошла", ex.getMessage());
    }

    @Test
    @DisplayName("Запись: недоступная игра закрывает запись")
    void joinRejectsUnavailableGame() {
        game.setStatus(GameStatus.RESERVED);
        GameSession session = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().plusDays(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(userService.findById(2L)).thenReturn(player);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.join(10L, 2L));

        assertTrue(ex.getMessage().contains("сейчас недоступна"));
    }

    @Test
    @DisplayName("Запись: повторная запись того же игрока отклоняется")
    void joinRejectsDuplicateParticipant() {
        GameSession session = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().plusDays(1));
        session.getParticipants().add(player);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(userService.findById(2L)).thenReturn(player);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.join(10L, 2L));

        assertEquals("Вы уже записаны на эту сессию", ex.getMessage());
    }

    @Test
    @DisplayName("Запись: при заполненной сессии свободных мест нет")
    void joinRejectsFullSession() {
        GameSession session = session(1, SessionStatus.SCHEDULED,
                LocalDateTime.now().plusDays(1));
        session.getParticipants().add(otherPlayer);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));
        when(userService.findById(2L)).thenReturn(player);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.join(10L, 2L));

        assertEquals("Свободных мест на этой сессии больше нет", ex.getMessage());
    }

    // ==================== Отмена записи ====================

    @Test
    @DisplayName("Отмена записи: игрок удаляется из списка участников")
    void leaveRemovesParticipant() {
        GameSession session = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().plusDays(1));
        session.getParticipants().add(player);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        service.leave(10L, 2L);

        assertFalse(session.isParticipant(2L));
        assertEquals(0, session.getParticipantsCount());
        verify(sessionRepository).save(session);
    }

    @Test
    @DisplayName("Отмена записи: нельзя отменить чужую запись")
    void leaveRejectsWhenNotSignedUp() {
        GameSession session = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().plusDays(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.leave(10L, 2L));

        assertEquals("Вы не записаны на эту сессию", ex.getMessage());
    }

    @Test
    @DisplayName("Отмена записи: завершённая сессия не изменяется")
    void leaveRejectsCompletedSession() {
        GameSession session = session(4, SessionStatus.COMPLETED,
                LocalDateTime.now().minusDays(1));
        session.getParticipants().add(player);
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.leave(10L, 2L));

        assertEquals("Запись на эту сессию уже закрыта", ex.getMessage());
    }

    // ==================== Управление сессией ====================

    @Test
    @DisplayName("Отмена сессии: статус меняется на CANCELLED")
    void cancelChangesStatus() {
        GameSession session = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().plusDays(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        service.cancel(10L);

        assertEquals(SessionStatus.CANCELLED, session.getStatus());
        verify(sessionRepository).save(session);
    }

    @Test
    @DisplayName("Отмена сессии: завершённую сессию отменить нельзя")
    void cancelRejectsCompletedSession() {
        GameSession session = session(4, SessionStatus.COMPLETED,
                LocalDateTime.now().minusDays(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(session));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.cancel(10L));

        assertEquals("Отменить можно только запланированную сессию", ex.getMessage());
    }

    // ==================== Плановое завершение ====================

    @Test
    @DisplayName("Планировщик переводит прошедшие сессии в COMPLETED")
    void completePastSessionsMarksThemCompleted() {
        GameSession first = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().minusHours(2));
        GameSession second = session(4, SessionStatus.SCHEDULED,
                LocalDateTime.now().minusDays(1));
        when(sessionRepository.findByStatusAndSessionDateBefore(
                any(SessionStatus.class), any(LocalDateTime.class)))
                .thenReturn(List.of(first, second));

        service.completePastSessions();

        assertEquals(SessionStatus.COMPLETED, first.getStatus());
        assertEquals(SessionStatus.COMPLETED, second.getStatus());
        verify(sessionRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("Планировщик не трогает базу, если прошедших сессий нет")
    void completePastSessionsDoesNothingWhenEmpty() {
        when(sessionRepository.findByStatusAndSessionDateBefore(
                any(SessionStatus.class), any(LocalDateTime.class)))
                .thenReturn(List.of());

        service.completePastSessions();

        verify(sessionRepository, never()).saveAll(anyList());
    }
}
