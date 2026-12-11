package ru.fa.boardgames.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Глобальный {@code @ControllerAdvice}, добавляющий информацию о текущем
 * аутентифицированном пользователе в модель каждого контроллера.
 *
 * Благодаря этому все шаблоны Thymeleaf могут обращаться к переменным
 * {@code currentUser} и {@code isAdmin} без явной передачи их в каждой модели.
 * Используется, например, в макете layout.html для отображения имени пользователя
 * в навигационной панели и условного показа пунктов меню для администратора.
 */
@ControllerAdvice
public class GlobalModelAttributeAdvice {

    @ModelAttribute
    public void addCurrentUser(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // Если пользователь анонимный (не залогинен) — ничего не добавляем
        if (auth == null || !auth.isAuthenticated()
                || !(auth.getPrincipal() instanceof SecurityUser)) {
            model.addAttribute("currentUser", null);
            model.addAttribute("isAuthenticated", false);
            model.addAttribute("isAdmin", false);
            return;
        }

        SecurityUser secUser = (SecurityUser) auth.getPrincipal();
        model.addAttribute("currentUser", secUser);
        model.addAttribute("isAuthenticated", true);
        // Проверка роли ADMIN для условного рендеринга элементов интерфейса
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);
    }
}
