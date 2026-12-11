package ru.dryclean.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Страница «Об авторе» (доступна всем авторизованным пользователям через главное меню).
 * Данные читаются из настроек {@code app.author.*}, поэтому их можно изменить без перекомпиляции.
 */
@Controller
public class AuthorController {

    private final String name;
    private final String group;
    private final String university;
    private final String email;
    private final String phone;
    private final String startDate;
    private final String endDate;

    public AuthorController(@Value("${app.author.name:Автор проекта}") String name,
                            @Value("${app.author.group:}") String group,
                            @Value("${app.author.university:}") String university,
                            @Value("${app.author.email:}") String email,
                            @Value("${app.author.phone:}") String phone,
                            @Value("${app.author.start-date:}") String startDate,
                            @Value("${app.author.end-date:}") String endDate) {
        this.name = name;
        this.group = group;
        this.university = university;
        this.email = email;
        this.phone = phone;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    /**
     * Показывает сведения об авторе: ФИО, группу и вуз, контакты, опыт работы с технологиями проекта
     * и даты начала и завершения работ.
     */
    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("name", name);
        model.addAttribute("group", group);
        model.addAttribute("university", university);
        model.addAttribute("email", email);
        model.addAttribute("phone", phone);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        return "about";
    }
}
