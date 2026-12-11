package ru.fa.boardgames.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;

/**
 * Контроллер стандартной конечной точки ошибок /error.
 *
 * Spring Boot перенаправляет необработанные ошибки (например, HTTP 404
 * при запросе несуществующего URL) на /error. Этот контроллер рендерит
 * для них ту же страницу error.html, что и {@link GlobalExceptionHandler},
 * обеспечивая единообразный пользовательский интерфейс для всех ошибок.
 *
 * Без него необработанные 404 показывали бы стандартную Whitelabel-страницу.
 */
@Controller
public class CustomErrorController implements ErrorController {

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        // Извлечение HTTP-кода из атрибутов запроса (добавляется Spring Boot)
        Object status = request.getAttribute("jakarta.servlet.error.status_code");
        int statusCode = status instanceof Integer ? (Integer) status : 500;

        // Заголовок и сообщение в зависимости от кода
        String title;
        String detail;
        switch (statusCode) {
            case 404:
                title = "Страница не найдена";
                detail = "Запрошенная страница не существует. Проверьте адрес или вернитесь на главную.";
                break;
            case 403:
                title = "Доступ запрещён";
                detail = "У вас недостаточно прав для просмотра этой страницы. " +
                         "Если вы считаете, что это ошибка, обратитесь к администратору.";
                break;
            case 405:
                title = "Метод не поддерживается";
                detail = "Запрошенный HTTP-метод не поддерживается для этого адреса.";
                break;
            default:
                title = "Внутренняя ошибка сервера";
                detail = "Произошла непредвиденная ошибка. Попробуйте повторить запрос позже.";
        }

        model.addAttribute("statusCode", statusCode);
        model.addAttribute("errorTitle", title);
        model.addAttribute("errorDetail", detail);
        model.addAttribute("requestPath", request.getAttribute("jakarta.servlet.error.request_uri"));
        model.addAttribute("timestamp", LocalDateTime.now());

        return "error";
    }
}
