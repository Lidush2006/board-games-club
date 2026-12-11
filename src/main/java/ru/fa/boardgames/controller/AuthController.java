package ru.fa.boardgames.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.fa.boardgames.dto.UserDto;
import ru.fa.boardgames.service.UserService;

/**
 * Контроллер аутентификации: страница логина и регистрация новых пользователей.
 *
 * Логин обрабатывается Spring Security: POST /login перехватывается фильтром
 * UsernamePasswordAuthenticationFilter — этому контроллеру достаточно отрисовать
 * страницу. Регистрация реализуется здесь: валидация формы, хэширование пароля,
 * сохранение пользователя с ролью PLAYER.
 */
@Controller
@RequestMapping
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Страница логина.
     * Параметры error/logout добавляются Spring Security при неудачной попытке
     * входа или после выхода — шаблон показывает соответствующее сообщение.
     */
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /**
     * Страница формы регистрации.
     */
    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("userDto", new UserDto());
        return "register";
    }

    /**
     * Обработка отправки формы регистрации.
     *
     * @Valid запускает валидацию полей UserDto (аннотации @NotBlank, @Size).
     * BindingResult содержит ошибки валидации — если они есть, возвращаем форму
     * с подсветкой ошибок. Иначе регистрируем пользователя и редиректим на логин.
     *
     * @param userDto           данные формы
     * @param bindingResult     результат валидации
     * @param redirectAttributes атрибуты для flash-сообщения после редиректа
     */
    @PostMapping("/register")
    public String registerSubmit(@Valid @ModelAttribute("userDto") UserDto userDto,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            // Возврат на форму с отображением ошибок валидации
            return "register";
        }
        try {
            userService.register(userDto);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Регистрация прошла успешно. Теперь вы можете войти.");
            return "redirect:/login?registered=true";
        } catch (Exception e) {
            // Бизнес-исключения (занятый логин, несовпадение паролей) — на форму с сообщением
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/register?error=true";
        }
    }
}
