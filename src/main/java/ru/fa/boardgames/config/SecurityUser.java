package ru.fa.boardgames.config;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * Расширение стандартного Spring Security {@link User}, добавляющее поля,
 * необходимые приложению: идентификатор пользователя и ФИО.
 *
 * Благодаря этому в контроллерах можно использовать
 *   @AuthenticationPrincipal SecurityUser currentUser
 * и напрямую получить id (для записи на сессию) и fullName (для отображения в интерфейсе),
 * не выполняя повторный запрос к БД.
 */
public class SecurityUser extends User {

    private final Long id;
    private final String fullName;

    /**
     * @param id          идентификатор пользователя в БД
     * @param username    логин
     * @param password    хэш пароля
     * @param authorities полномочия (роли)
     * @param fullName    ФИО для отображения
     */
    public SecurityUser(Long id, String username, String password,
                        Collection<? extends GrantedAuthority> authorities,
                        String fullName) {
        super(username, password, authorities);
        this.id = id;
        this.fullName = fullName;
    }

    public Long getId() { return id; }

    public String getFullName() { return fullName; }
}
