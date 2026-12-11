package ru.dryclean.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Данные шагов восстановления пароля: e-mail, код из письма, новый пароль. */
public class ForgotPasswordForm {

    @NotBlank(message = "Введите e-mail, указанный при регистрации", groups = Step1.class)
    @Email(message = "Некорректный адрес электронной почты", groups = Step1.class)
    private String email;

    @NotBlank(message = "Введите код из письма", groups = Step2.class)
    @Pattern(regexp = "\\d{6}", message = "Код состоит из 6 цифр", groups = Step2.class)
    private String code;

    @NotBlank(message = "Введите новый пароль", groups = Step3.class)
    @Size(min = 6, max = 64, message = "Пароль должен содержать от 6 до 64 символов", groups = Step3.class)
    private String password;

    @NotBlank(message = "Повторите новый пароль", groups = Step3.class)
    private String confirmPassword;

    /** Группа проверки: ввод e-mail. */
    public interface Step1 { }
    /** Группа проверки: ввод кода. */
    public interface Step2 { }
    /** Группа проверки: ввод нового пароля. */
    public interface Step3 { }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
