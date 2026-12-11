package ru.fa.boardgames.config;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fa.boardgames.entity.User;
import ru.fa.boardgames.repository.UserRepository;

import java.util.Collections;

/**
 * Реализация UserDetailsService для Spring Security.
 *
 * Загружает пользователя из БД по логину и преобразует его в объект UserDetails,
 * который Spring Security использует для аутентификации и авторизации.
 *
 * Роли из перечисления Role преобразуются в полномочия (authorities)
 * с префиксом ROLE_ (требование Spring Security): ROLE_ADMIN, ROLE_PLAYER.
 *
 * @Service + @Transactional(readOnly = true): чтение в транзакции только для чтения
 * (оптимизация — Hibernate не отслеживает изменения для dirty checking).
 */
@Service
@Transactional(readOnly = true)
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Поиск пользователя в БД. Если не найден — бросаем UsernameNotFoundException,
        // Spring Security преобразует его в сообщение "Bad credentials".
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Пользователь с логином '" + username + "' не найден"));

        // Преобразование роли в authority с обязательным префиксом ROLE_.
        // Это позволяет использовать в security hasRole('ADMIN') — префикс добавляется автоматически.
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + user.getRole().name());

        // Возвращаем кастомный SecurityUser, который дополнительно хранит id и ФИО.
        // Это позволяет контроллерам получать id через @AuthenticationPrincipal
        // без повторного обращения к БД.
        return new SecurityUser(
                user.getId(),
                user.getUsername(),
                user.getPassword(),
                Collections.singletonList(authority),
                user.getFullName());
    }
}
