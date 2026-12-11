package ru.dryclean.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Глобальная обработка ошибок веб-слоя: приложение не должно завершаться аварийно,
 * пользователь получает понятное сообщение.
 */
@ControllerAdvice(basePackages = "ru.dryclean.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Бизнес-ошибка: возврат на предыдущую страницу со всплывающим сообщением.
     */
    @ExceptionHandler(BusinessException.class)
    public String handleBusiness(BusinessException e, HttpServletRequest request, HttpServletResponse response,
                                 Model model, RedirectAttributes ra) {
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            // при ошибке на странице просмотра показываем страницу с сообщением (без циклических перенаправлений)
            response.setStatus(HttpStatus.BAD_REQUEST.value());
            model.addAttribute("status", 400);
            model.addAttribute("title", "Действие недоступно");
            model.addAttribute("message", e.getMessage());
            return "error/generic";
        }
        ra.addFlashAttribute("error", e.getMessage());
        return "redirect:" + backUrl(request);
    }

    /**
     * Нарушение ограничений БД (например, удаление используемой записи).
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public String handleIntegrity(DataIntegrityViolationException e, HttpServletRequest request, RedirectAttributes ra) {
        log.warn("Нарушение целостности данных", e);
        ra.addFlashAttribute("error", "Операция невозможна: запись связана с другими данными или значение уже существует.");
        return "redirect:" + backUrl(request);
    }

    /**
     * Объект не найден.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ModelAndView handleNotFound(ResourceNotFoundException e) {
        return errorView(HttpStatus.NOT_FOUND, "Страница не найдена", e.getMessage());
    }

    /**
     * Некорректный параметр в адресе (например, нечисловой идентификатор).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ModelAndView handleBadParam(MethodArgumentTypeMismatchException e) {
        return errorView(HttpStatus.BAD_REQUEST, "Некорректный запрос", "Параметр «" + e.getName() + "» имеет недопустимое значение.");
    }

    /**
     * Любая непредвиденная ошибка. Ошибки доступа передаются Spring Security.
     */
    @ExceptionHandler(Exception.class)
    public ModelAndView handleOther(Exception e) throws Exception {
        if (e instanceof AccessDeniedException) {
            throw e;
        }
        log.error("Непредвиденная ошибка", e);
        return errorView(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера",
                "Что-то пошло не так. Попробуйте повторить действие или вернитесь на главную страницу.");
    }

    private ModelAndView errorView(HttpStatus status, String title, String message) {
        ModelAndView mv = new ModelAndView("error/generic");
        mv.setStatus(status);
        mv.addObject("status", status.value());
        mv.addObject("title", title);
        mv.addObject("message", message);
        return mv;
    }

    private String backUrl(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        String host = request.getScheme() + "://" + request.getServerName();
        if (referer != null && referer.startsWith(host)) {
            int idx = referer.indexOf('/', host.length());
            String path = idx >= 0 ? referer.substring(idx) : "/";
            if (path.startsWith("//")) {
                return "/";
            }
            return path;
        }
        return "/";
    }
}
