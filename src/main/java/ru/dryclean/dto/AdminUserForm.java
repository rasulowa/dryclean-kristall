package ru.dryclean.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Форма создания пользователя администратором. */
public class AdminUserForm {

    @NotBlank(message = "Введите логин")
    @Size(min = 3, max = 40, message = "Логин должен содержать от 3 до 40 символов")
    @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Логин может содержать латинские буквы, цифры и символы . _ -")
    private String username;

    @NotBlank(message = "Введите пароль")
    @Size(min = 6, max = 64, message = "Пароль должен содержать от 6 до 64 символов")
    private String password;

    @NotBlank(message = "Выберите роль")
    private String role;

    @Size(max = 120, message = "ФИО не должно превышать 120 символов")
    private String fullName;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
}
