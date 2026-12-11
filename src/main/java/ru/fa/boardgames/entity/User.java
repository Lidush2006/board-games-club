package ru.fa.boardgames.entity;

import jakarta.persistence.*;
import ru.fa.boardgames.entity.enums.Role;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Сущность "Пользователь" — отображение на таблицу users.
 *
 * Аннотации JPA (jakarta.persistence.*) связывают Java-класс со строкой БД:
 *   - @Entity            — помечает класс как персистентный;
 *   - @Table             — задаёт имя таблицы (по умолчанию = имя класса);
 *   - @Id + @GeneratedValue — первичный ключ с автоинкрементом (BIGSERIAL);
 *   - @Enumerated(STRING)— значение перечисления хранится как строка, а не как порядковый номер
 *                          (это устойчиво к изменению порядка констант).
 *
 * Связь "один-ко-многим" с GameSession: у пользователя много сессий.
 * FetchType.LAZY — коллекция сессий подгружается только при обращении к ней,
 * что исключает избыточные JOIN при простом выводе списка пользователей.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    /** Хэш пароля BCrypt. Открытый пароль в БД не хранится. */
    @Column(name = "password", nullable = false, length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    /** Сессии пользователя. mappedBy указывает, что владельцем связи является GameSession.user. */
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true,
               fetch = FetchType.LAZY)
    private List<GameSession> sessions = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Callback-методы JPA: автоматически проставляют метки времени
     * перед сохранением (@PrePersist) и перед обновлением (@PreUpdate).
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // --- Конструкторы ---

    public User() {
        // Конструктор по умолчанию обязателен для JPA (Hibernate создаёт экземпляр через рефлексию)
    }

    public User(String username, String password, Role role, String fullName) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.fullName = fullName;
    }

    // --- Геттеры и сеттеры ---
    // Явные (без Lombok) — чтобы код был прозрачным и понятным для объяснения в ПЗ.

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public List<GameSession> getSessions() { return sessions; }
    public void setSessions(List<GameSession> sessions) { this.sessions = sessions; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public String toString() {
        return "User{id=" + id + ", username='" + username + "', role=" + role +
               ", fullName='" + fullName + "'}";
    }
}
