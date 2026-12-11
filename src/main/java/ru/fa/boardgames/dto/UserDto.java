package ru.fa.boardgames.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO для формы регистрации пользователя.
 *
 * Содержит только поля, вводимые пользователем: логин, открытый пароль (дважды —
 * для проверки совпадения), ФИО. Пароль в открытом виде НЕ передаётся в сущность
 * и не сохраняется в БД — сервис хэширует его через BCryptPasswordEncoder.
 */
public class UserDto {

    @NotBlank(message = "Логин обязателен для заполнения")
    @Size(min = 3, max = 50, message = "Логин должен содержать от 3 до 50 символов")
    private String username;

    @NotBlank(message = "Пароль обязателен для заполнения")
    @Size(min = 5, max = 50, message = "Пароль должен содержать от 5 до 50 символов")
    private String password;

    /** Повторный ввод пароля — проверяется в сервисе на совпадение с password. */
    @NotBlank(message = "Повторите пароль")
    private String confirmPassword;

    @NotBlank(message = "ФИО обязательно для заполнения")
    @Size(max = 150, message = "ФИО не должно превышать 150 символов")
    private String fullName;

    // --- Конструкторы ---

    public UserDto() {
        // Пустой конструктор для привязки данных формы
    }

    // --- Геттеры и сеттеры ---

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
}
