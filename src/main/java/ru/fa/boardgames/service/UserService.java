package ru.fa.boardgames.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fa.boardgames.dto.UserDto;
import ru.fa.boardgames.entity.User;
import ru.fa.boardgames.entity.enums.Role;
import ru.fa.boardgames.exception.BusinessException;
import ru.fa.boardgames.exception.ResourceNotFoundException;
import ru.fa.boardgames.repository.UserRepository;

import java.util.List;

/**
 * Сервисный слой для пользователей.
 *
 * Содержит бизнес-логику: регистрация с хэшированием пароля, проверка уникальности
 * логина, управление пользователями (для администратора).
 *
 * @Service — bean сервисного слоя, обнаруживается компонентным сканированием.
 * @Transactional — методы, изменяющие данные, выполняются в транзакции.
 *
 * PasswordEncoder внедряется через конструктор (боб определён в SecurityConfig).
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Регистрация нового пользователя.
     *
     * Шаги:
     *   1. Проверка совпадения пароля и его подтверждения.
     *   2. Проверка уникальности логина (если занят — BusinessException).
     *   3. Хэширование пароля алгоритмом BCrypt.
     *   4. Сохранение пользователя с ролью PLAYER (администраторов создаёт только админ).
     *
     * @param dto данные формы регистрации
     * @return сохранённый пользователь (с присвоенным id)
     * @throws BusinessException если пароли не совпадают или логин занят
     */
    @Transactional
    public User register(UserDto dto) {
        // 1. Проверка совпадения паролей
        if (dto.getPassword() == null || !dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("Введённые пароли не совпадают");
        }

        // 2. Уникальность логина
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new BusinessException("Логин '" + dto.getUsername() + "' уже занят");
        }

        // 3. Создание сущности: хэшируем пароль, роль по умолчанию — PLAYER
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(Role.PLAYER);
        user.setFullName(dto.getFullName());

        // 4. Сохранение
        return userRepository.save(user);
    }

    /**
     * Поиск пользователя по логину — используется при аутентификации.
     */
    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь", username));
    }

    /**
     * Поиск пользователя по id — используется при записи на сессию
     * (контроллер передаёт id аутентифицированного пользователя).
     */
    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь", id));
    }

    /**
     * Список всех пользователей — для страницы управления пользователями (только ADMIN).
     */
    @Transactional(readOnly = true)
    public List<User> findAll() {
        return userRepository.findAll();
    }

    /**
     * Удаление пользователя по id (только ADMIN).
     *
     * @param id идентификатор пользователя
     */
    @Transactional
    public void delete(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("Пользователь", id);
        }
        userRepository.deleteById(id);
    }

    /**
     * Подсчёт числа пользователей — для страницы статистики.
     */
    @Transactional(readOnly = true)
    public long count() {
        return userRepository.count();
    }
}
