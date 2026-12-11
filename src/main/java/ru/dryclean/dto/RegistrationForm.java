package ru.dryclean.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Форма регистрации нового клиента. */
public class RegistrationForm {

    @NotBlank(message = "Введите логин")
    @Size(min = 3, max = 40, message = "Логин должен содержать от 3 до 40 символов")
    @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Логин может содержать латинские буквы, цифры и символы . _ -")
    private String username;

    @NotBlank(message = "Введите пароль")
    @Size(min = 6, max = 64, message = "Пароль должен содержать от 6 до 64 символов")
    private String password;

    @NotBlank(message = "Повторите пароль")
    private String confirmPassword;

    @NotBlank(message = "Введите ФИО")
    @Size(max = 120, message = "ФИО не должно превышать 120 символов")
    private String fullName;

    @Pattern(regexp = "^[+0-9()\\-\\s]{0,20}$", message = "Телефон: допустимы цифры, пробелы, + ( ) -")
    private String phone;

    @NotBlank(message = "Введите e-mail (он нужен для восстановления пароля)")
    @Email(message = "Некорректный адрес электронной почты")
    @Size(max = 120, message = "E-mail не должен превышать 120 символов")
    private String email;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
