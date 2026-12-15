package ru.fa.boardgames.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Конфигурация Spring Security 6 (Spring Boot 3).
 *
 * Определяет:
 *   - бин {@link PasswordEncoder} (BCrypt) — используется в UserService для хэширования паролей;
 *   - бин {@link SecurityFilterChain} — цепочка фильтров с правилами авторизации;
 *   - бин {@link DaoAuthenticationProvider} — связывает UserDetailsService и PasswordEncoder.
 *
 * DSL на лямбдах (новый стиль Spring Security 6): каждый конфигуратор принимает
 * лямбду, что делает код декларативным и читаемым.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    public SecurityConfig(CustomUserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    /**
     * Кодировщик паролей BCrypt (стоимость 10 по умолчанию).
     * BCrypt — адаптивная хэш-функция с солью, устойчивая к атакам по радужным таблицам.
     * Один и тот же пароль даёт разные хэши при каждом кодировании (разная соль).
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Провайдер аутентификации: берёт хэш пароля из UserDetailsService и сверяет
     * с введённым паролем через PasswordEncoder.matches().
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * AuthenticationManager — публикуется как бин, чтобы при необходимости
     * программно выполнять аутентификацию (в данном проекте не используется напрямую,
     * но требуется некоторыми стартерами).
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * Цепочка фильтров безопасности с правилами маршрутизации.
     *
     * Правила доступа (порядок важен — первое совпадение выигрывает):
     *   - /login, /register, /about, /error, статика — доступны всем (permitAll);
     *   - /games (просмотр каталога) — доступны всем;
     *   - /games/new, /games/{id}/edit, /games/{id}/delete, /users/** - только ADMIN;
     *   - создание, отмена и удаление сессий - только ADMIN;
     *   - запись на сессии и /stats - аутентифицированным пользователям;
     *   - всё остальное — requires authentication.
     *
     * Форма логина: страница /login, при успехе — редирект на /.
     * Выход: /logout с очисткой сессии и редиректом на /login.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Авторизация по URL
            .authorizeHttpRequests(auth -> auth
                // Публичные маршруты
                .requestMatchers(
                    "/", "/login", "/register", "/about", "/error",
                    "/css/**", "/js/**", "/images/**", "/favicon.ico"
                ).permitAll()
                // Просмотр каталога игр доступен всем
                .requestMatchers("/games", "/games/").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/games").permitAll()
                // Мутации каталога игр и управление пользователями — только ADMIN
                .requestMatchers("/games/new", "/games/*/edit", "/games/*/update",
                                 "/games/*/delete", "/games/save", "/users/**").hasRole("ADMIN")
                // Создание, отмена и удаление сессий - административные функции
                .requestMatchers("/sessions/new", "/sessions/create",
                                 "/sessions/*/cancel", "/sessions/*/delete").hasRole("ADMIN")
                // Запись на сессию, отмена записи и статистика - аутентифицированным
                .requestMatchers("/sessions/**", "/stats").authenticated()
                // Всё остальное — аутентификация обязательна
                .anyRequest().authenticated()
            )
            // Форма логина
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/games", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            // Выход
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );
            // CSRF-защита оставлена включённой (поведение Spring Security по умолчанию).
            // Токен автоматически добавляется в формы с атрибутом th:action,
            // поэтому шаблоны входа, регистрации, выхода, игр и сессий дорабатывать не нужно.
        return http.build();
    }
}
