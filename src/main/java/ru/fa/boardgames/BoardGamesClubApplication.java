package ru.fa.boardgames;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Точка входа в приложение "Информационно-справочная система клуба настольных игр".
 *
 * Аннотация {@code @SpringBootApplication} включает:
 *   - автонастройку (@EnableAutoConfiguration) — Spring Boot подбирает конфигурацию
 *     по классам в classpath (наличие Thymeleaf, JPA, Security автоматически
 *     активирует соответствующие стартеры);
 *   - сканирование компонентов (@ComponentScan) — в пакете ru.fa.boardgames и вложенных;
 *   - конфигурацию (@Configuration) — сам класс может содержать бины.
 *
 * Запуск: java -jar board-games-club.jar  либо  mvn spring-boot:run
 */
@SpringBootApplication
@EnableScheduling
public class BoardGamesClubApplication {

    /**
     * Главный метод: делегирует запуск в {@link SpringApplication},
     * которое поднимает встроенный Tomcat (порт 8080) и контекст Spring.
     *
     * @param args аргументы командной строки (не используются)
     */
    public static void main(String[] args) {
        SpringApplication.run(BoardGamesClubApplication.class, args);
    }
}
