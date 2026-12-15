package ru.fa.boardgames.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;

/**
 * Глобальный обработчик исключений.
 *
 * Аннотация @ControllerAdvice перехватывает исключения из всех контроллеров приложения.
 * Это критически важно для надёжности: вместо «белого экрана» с трассировкой стека
 * и HTTP 500 пользователь получает понятную страницу с описанием ошибки.
 *
 * Принципы обработки:
 *   - конкретные исключения → конкретные HTTP-коды (404, 400);
 *   - непредвиденные исключения → HTTP 500 с общим сообщением (трассировка пишется в лог, а не в UI);
 *   - во всех случаях возвращается модель с контекстом ошибки для шаблона error.html.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Ресурс не найден → HTTP 404.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ModelAndView handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        log.warn("404: {} (путь: {})", ex.getMessage(), request.getRequestURI());
        return buildErrorView(404, "Ресурс не найден", ex.getMessage(), request);
    }

    /**
     * Несуществующий адрес → HTTP 404.
     *
     * Spring 6 вместо «тихого» 404 выбрасывает NoResourceFoundException,
     * и без этого обработчика такой запрос попал бы в общий обработчик
     * и отдал бы страницу 500.
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ModelAndView handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        log.warn("404: {} (путь: {})", ex.getMessage(), request.getRequestURI());
        return buildErrorView(404, "Страница не найдена",
                "Запрошенная страница не существует. Проверьте адрес или вернитесь на главную.",
                request);
    }

    /**
     * Нарушение бизнес-правил → HTTP 400.
     */
    @ExceptionHandler(BusinessException.class)
    public ModelAndView handleBusiness(BusinessException ex, HttpServletRequest request) {
        log.warn("400: {} (путь: {})", ex.getMessage(), request.getRequestURI());
        return buildErrorView(400, "Ошибка в данных", ex.getMessage(), request);
    }

    /**
     * Ошибка валидации формы (@Valid) → HTTP 400 с детальным списком ошибок по полям.
     * MethodArgumentNotValidException бросается, когда данные формы не проходят
     * проверку аннотаций Jakarta Validation.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ModelAndView handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        log.warn("Ошибка валидации формы: {}", ex.getMessage());
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Проверьте корректность введённых данных");
        return buildErrorView(400, "Ошибка валидации", detail, request);
    }

    /**
     * Все прочие непредвиденные исключения → HTTP 500.
     * Подробная трассировка пишется в лог, пользователю показывается общее сообщение.
     */
    @ExceptionHandler(Exception.class)
    public ModelAndView handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Непредвиденная ошибка при обработке запроса {}", request.getRequestURI(), ex);
        return buildErrorView(500, "Внутренняя ошибка сервера",
                "Произошла непредвиденная ошибка. Администратор уже уведомлён. " +
                "Попробуйте повторить запрос позже или вернитесь на главную страницу.",
                request);
    }

    /**
     * Построение модели для шаблона error.html.
     *
     * @param status  HTTP-код
     * @param title   заголовок ошибки
     * @param detail  детальное сообщение
     * @param request HTTP-запрос (для контекста: путь, время)
     * @return ModelAndView с шаблоном "error"
     */
    private ModelAndView buildErrorView(int status, String title, String detail, HttpServletRequest request) {
        ModelAndView mav = new ModelAndView("error");
        // Важно: без setStatus() страница ошибки отдавалась бы с HTTP 200
        mav.setStatus(HttpStatus.valueOf(status));
        mav.addObject("statusCode", status);
        mav.addObject("errorTitle", title);
        mav.addObject("errorDetail", detail);
        mav.addObject("requestPath", request.getRequestURI());
        mav.addObject("timestamp", LocalDateTime.now());
        return mav;
    }
}
