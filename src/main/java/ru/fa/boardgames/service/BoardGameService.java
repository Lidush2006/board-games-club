package ru.fa.boardgames.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fa.boardgames.dto.BoardGameDto;
import ru.fa.boardgames.dto.GamePopularityDto;
import ru.fa.boardgames.entity.BoardGame;
import ru.fa.boardgames.entity.enums.GameStatus;
import ru.fa.boardgames.exception.BusinessException;
import ru.fa.boardgames.exception.ResourceNotFoundException;
import ru.fa.boardgames.repository.BoardGameRepository;

import java.util.List;
import java.util.Set;

/**
 * Сервисный слой для настольных игр.
 *
 * Реализует бизнес-логику каталога игр:
 *   - вывод списка с поиском и сортировкой;
 *   - CRUD-операции (добавление, редактирование, удаление);
 *   - получение топ-5 популярных игр.
 *
 * Сервис изолирует контроллеры от репозитория: контроллеры не знают о JPA,
 * а репозиторий не знает о HTTP. Это ключевое преимущество трёхзвенной архитектуры.
 */
@Service
public class BoardGameService {

    /** Разрешённые поля сортировки (whitelist) — защита от ошибок и подмены параметра. */
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "title", "publisher", "minPlayers", "maxPlayers", "playTime", "status");

    private final BoardGameRepository boardGameRepository;

    public BoardGameService(BoardGameRepository boardGameRepository) {
        this.boardGameRepository = boardGameRepository;
    }

    /**
     * Получение списка игр с поиском и сортировкой.
     *
     * Алгоритм:
     *   1. Если поисковый запрос пустой или null — возвращаем все игры с указанной сортировкой.
     *   2. Иначе ищем игры, где название ИЛИ издатель содержат запрос (без учёта регистра).
     *
     * Сортировка задаётся параметрами sortField (title/publisher/minPlayers/maxPlayers/playTime)
     * и sortDir (asc/desc). Spring Data Sort безопасно формирует ORDER BY —
     * это параметризованная защита от SQL-инъекций в порядке сортировки.
     *
     * @param query     поисковый запрос (может быть null/пустым)
     * @param sortField поле сортировки
     * @param sortDir   направление (asc/desc)
     * @return список игр
     */
    @Transactional(readOnly = true)
    public List<BoardGame> searchAndSort(String query, String sortField, String sortDir) {
        // Нормализация параметров сортировки: неизвестное поле сбрасывается на title.
        // Whitelist не даёт передать произвольное имя свойства и получить 500.
        String field = (sortField != null && ALLOWED_SORT_FIELDS.contains(sortField))
                ? sortField : "title";
        String dir = ("desc".equalsIgnoreCase(sortDir)) ? "desc" : "asc";
        Sort sort = Sort.by(Sort.Direction.fromString(dir), field);

        // Нормализация запроса: пустой → null, чтобы ветвление было прозрачным
        String q = (query == null || query.isBlank()) ? null : query.trim();

        if (q == null) {
            return boardGameRepository.findAll(sort);
        }
        // Передаём один и тот же запрос в оба поля: Spring Data сформирует
        // WHERE LOWER(title) LIKE LOWER('%q%') OR LOWER(publisher) LIKE LOWER('%q%')
        return boardGameRepository
                .findByTitleContainingIgnoreCaseOrPublisherContainingIgnoreCase(q, q, sort);
    }

    /**
     * Получение игры по id. Бросает ResourceNotFoundException, если не найдена.
     */
    @Transactional(readOnly = true)
    public BoardGame findById(Long id) {
        return boardGameRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Игра", id));
    }

    /**
     * Список всех игр — для выпадающего списка в форме записи на сессию.
     */
    @Transactional(readOnly = true)
    public List<BoardGame> findAll() {
        return boardGameRepository.findAll(Sort.by("title"));
    }

    /**
     * Игры, доступные для записи (статус AVAILABLE).
     * Используется в выпадающем списке формы записи на сессию.
     */
    @Transactional(readOnly = true)
    public List<BoardGame> findAvailable() {
        return boardGameRepository.findByStatusOrderByTitleAsc(GameStatus.AVAILABLE);
    }

    /**
     * Сохранение (создание или обновление) игры.
     * Принимает DTO, преобразует в сущность и сохраняет.
     *
     * @param dto данные формы
     * @return сохранённая сущность
     */
    @Transactional
    public BoardGame save(BoardGameDto dto) {
        if (dto.getMinPlayers() != null && dto.getMaxPlayers() != null
                && dto.getMaxPlayers() < dto.getMinPlayers()) {
            throw new BusinessException(
                    "Максимальное количество игроков не может быть меньше минимального");
        }

        // Создание новой игры
        if (dto.getId() == null) {
            return boardGameRepository.save(dto.toEntity());
        }

        // Обновление: загружаем управляемую сущность и меняем только скалярные поля.
        // Нельзя сохранять новый BoardGame с пустой коллекцией sessions — из-за
        // orphanRemoval это удалило бы все сессии редактируемой игры.
        BoardGame game = findById(dto.getId());
        game.setTitle(dto.getTitle());
        game.setPublisher(dto.getPublisher());
        game.setMinPlayers(dto.getMinPlayers());
        game.setMaxPlayers(dto.getMaxPlayers());
        game.setPlayTime(dto.getPlayTime());
        game.setStatus(dto.getStatus() != null ? dto.getStatus() : GameStatus.AVAILABLE);
        return boardGameRepository.save(game);
    }

    /**
     * Удаление игры по id. Каскадно удаляются связанные сессии (ON DELETE CASCADE в БД).
     *
     * @param id идентификатор игры
     */
    @Transactional
    public void delete(Long id) {
        if (!boardGameRepository.existsById(id)) {
            throw new ResourceNotFoundException("Игра", id);
        }
        boardGameRepository.deleteById(id);
    }

    /**
     * Подсчёт числа игр — для статистики.
     */
    @Transactional(readOnly = true)
    public long count() {
        return boardGameRepository.count();
    }

    /**
     * Топ-5 популярных игр по числу сессий.
     * Запрос выполняется в репозитории (JPQL с GROUP BY + ORDER BY COUNT DESC).
     *
     * @return список DTO с названием и числом сессий
     */
    @Transactional(readOnly = true)
    public List<GamePopularityDto> getTop5PopularGames() {
        // PageRequest ограничивает выборку пятью записями (аналог LIMIT 5)
        List<GamePopularityDto> top = boardGameRepository.findTop5PopularGames(PageRequest.of(0, 5));
        // Если данных нет — возвращаем пустой список, шаблон отрисует заглушку
        return top;
    }
}
