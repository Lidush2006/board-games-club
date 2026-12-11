package ru.fa.boardgames.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Контроллер статических информационных страниц.
 *
 * Страница «Об авторе» содержит сведения о разработчике проекта:
 * ФИО, группа, краткое описание опыта. Данные подставляются прямо в шаблон
 * about.html и легко редактируются без перекомпиляции.
 *
 * Аналогично можно добавить страницу с описанием проекта (/about/project),
 * но в рамках курсового проекта достаточно одной страницы.
 */
@Controller
public class AboutController {

    @GetMapping("/about")
    public String aboutPage() {
        // Шаблон about.html содержит все данные о авторе прямо в разметке.
        // Возвращает только имя вида без модели.
        return "about";
    }
}
