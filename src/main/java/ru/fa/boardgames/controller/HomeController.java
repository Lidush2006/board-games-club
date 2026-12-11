package ru.fa.boardgames.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Контроллер корневого маршрута.
 *
 * Перенаправляет запрос "/" на "/games" — главную страницу каталога игр.
 * Это точка входа для пользователей после загрузки приложения.
 */
@Controller
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "redirect:/games";
    }
}
