package ru.fa.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.fa.boardgames.entity.User;

import java.util.Optional;

/**
 * Репозиторий пользователей.
 *
 * Spring Data JPA автоматически реализует методы на основе соглашения об именовании:
 * Spring анализирует имя метода (findByUsername) и генерирует SQL
 *   SELECT * FROM users WHERE username = ?
 * Используются параметризованные PreparedStatement — это базовая защита от SQL-инъекций.
 *
 * Дополнительных запросов писать не нужно: стандартных методов JpaRepository
 * (save, findById, findAll, deleteById) достаточно для CRUD.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Поиск пользователя по логину. Возвращает Optional, чтобы вызывающий
     * код явно обработал случай "пользователь не найден".
     * Используется в UserDetailsService при аутентификации.
     *
     * @param username логин пользователя
     * @return Optional с пользователем или пустой
     */
    Optional<User> findByUsername(String username);

    /**
     * Проверка существования логина — для проверки уникальности при регистрации.
     *
     * @param username логин
     * @return true, если логин уже занят
     */
    boolean existsByUsername(String username);
}
