package ru.dryclean.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.dryclean.dto.ForgotPasswordForm;
import ru.dryclean.dto.RegistrationForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.service.PasswordResetService;
import ru.dryclean.service.UserService;

/**
 * Вход, регистрация и восстановление пароля.
 */
@Controller
public class AuthController {

    private final UserService userService;
    private final PasswordResetService reset;

    public AuthController(UserService userService, PasswordResetService reset) {
        this.userService = userService;
        this.reset = reset;
    }

    /** Страница входа. */
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** Форма регистрации клиента. */
    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "register";
    }

    /** Обработка регистрации: проверка данных и создание учётной записи клиента. */
    @PostMapping("/register")
    public String register(@Valid @org.springframework.web.bind.annotation.ModelAttribute("form") RegistrationForm form,
                           BindingResult result, Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.registerClient(form);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "register";
        }
        ra.addFlashAttribute("success", "Регистрация выполнена. Теперь войдите в систему.");
        return "redirect:/login";
    }

    private static final String SESSION_EMAIL = "resetEmail";
    private static final String SESSION_VERIFIED = "resetVerified";

    /** Шаг 1: форма ввода e-mail. */
    @GetMapping("/forgot-password")
    public String forgotForm(Model model, HttpSession session) {
        session.removeAttribute(SESSION_EMAIL);
        session.removeAttribute(SESSION_VERIFIED);
        model.addAttribute("form", new ForgotPasswordForm());
        return "forgot-password";
    }

    /** Шаг 1: отправка кода на e-mail. */
    @PostMapping("/forgot-password")
    public String sendCode(@Validated(ForgotPasswordForm.Step1.class)
                           @ModelAttribute("form") ForgotPasswordForm form,
                           BindingResult result, Model model, HttpSession session) {
        if (result.hasErrors()) {
            return "forgot-password";
        }
        try {
            reset.sendCode(form.getEmail());
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "forgot-password";
        }
        session.setAttribute(SESSION_EMAIL, form.getEmail().trim());
        session.removeAttribute(SESSION_VERIFIED);
        return "redirect:/forgot-password/code";
    }

    /** Шаг 2: ввод кода и таймер повторной отправки. */
    @GetMapping("/forgot-password/code")
    public String codeForm(Model model, HttpSession session) {
        String email = (String) session.getAttribute(SESSION_EMAIL);
        if (email == null) {
            return "redirect:/forgot-password";
        }
        fillCodeModel(model, email);
        model.addAttribute("form", new ForgotPasswordForm());
        return "forgot-code";
    }

    private void fillCodeModel(Model model, String email) {
        model.addAttribute("maskedEmail", PasswordResetService.mask(email));
        model.addAttribute("secondsLeft", reset.secondsUntilResend(email));
        model.addAttribute("demoCode", reset.demoCode(email));
    }

    /** Шаг 2: проверка введённого кода. */
    @PostMapping("/forgot-password/verify")
    public String verify(@Validated(ForgotPasswordForm.Step2.class)
                         @ModelAttribute("form") ForgotPasswordForm form,
                         BindingResult result, Model model, HttpSession session) {
        String email = (String) session.getAttribute(SESSION_EMAIL);
        if (email == null) {
            return "redirect:/forgot-password";
        }
        if (!result.hasErrors()) {
            try {
                reset.verify(email, form.getCode());
                session.setAttribute(SESSION_VERIFIED, Boolean.TRUE);
                return "redirect:/forgot-password/new";
            } catch (BusinessException e) {
                model.addAttribute("verifyError", e.getMessage());
            }
        }
        fillCodeModel(model, email);
        return "forgot-code";
    }

    /** Шаг 2: повторная отправка кода (не чаще раза в 30 секунд). */
    @PostMapping("/forgot-password/resend")
    public String resend(HttpSession session, RedirectAttributes ra) {
        String email = (String) session.getAttribute(SESSION_EMAIL);
        if (email == null) {
            return "redirect:/forgot-password";
        }
        try {
            reset.sendCode(email);
            ra.addFlashAttribute("success", "Код отправлен повторно.");
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/forgot-password/code";
    }

    /** Шаг 3: форма нового пароля. */
    @GetMapping("/forgot-password/new")
    public String newPasswordForm(Model model, HttpSession session) {
        String email = (String) session.getAttribute(SESSION_EMAIL);
        if (email == null || session.getAttribute(SESSION_VERIFIED) == null || !reset.isVerified(email)) {
            return "redirect:/forgot-password";
        }
        model.addAttribute("form", new ForgotPasswordForm());
        return "forgot-new";
    }

    /** Шаг 3: сохранение нового пароля. */
    @PostMapping("/forgot-password/new")
    public String changePassword(@Validated(ForgotPasswordForm.Step3.class)
                                 @ModelAttribute("form") ForgotPasswordForm form,
                                 BindingResult result, Model model, HttpSession session, RedirectAttributes ra) {
        String email = (String) session.getAttribute(SESSION_EMAIL);
        if (email == null || session.getAttribute(SESSION_VERIFIED) == null || !reset.isVerified(email)) {
            return "redirect:/forgot-password";
        }
        if (result.hasErrors()) {
            return "forgot-new";
        }
        try {
            reset.changePassword(email, form.getPassword(), form.getConfirmPassword());
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "forgot-new";
        }
        session.removeAttribute(SESSION_EMAIL);
        session.removeAttribute(SESSION_VERIFIED);
        ra.addFlashAttribute("success", "Пароль изменён. Войдите с новым паролем.");
        return "redirect:/login";
    }
}
