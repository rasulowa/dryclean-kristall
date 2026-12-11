package ru.dryclean.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.dryclean.dto.AdminUserForm;
import ru.dryclean.dto.ServiceForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.model.CleaningService;
import ru.dryclean.model.Role;
import ru.dryclean.service.CatalogService;
import ru.dryclean.service.OrderService;
import ru.dryclean.service.UserService;

import java.util.List;

/**
 * Администрирование: услуги и тарифы, пользователи и роли, удаление заказов.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final CatalogService catalog;
    private final UserService userService;
    private final OrderService orderService;

    public AdminController(CatalogService catalog, UserService userService, OrderService orderService) {
        this.catalog = catalog;
        this.userService = userService;
        this.orderService = orderService;
    }

    // ------------------------------------------------------------ услуги

    /** Форма новой услуги. */
    @GetMapping("/services/new")
    public String newService(Model model) {
        model.addAttribute("form", new ServiceForm());
        model.addAttribute("title", "Новая услуга");
        return "services/form";
    }

    /** Форма редактирования услуги. */
    @GetMapping("/services/{id}/edit")
    public String editService(@PathVariable Long id, Model model) {
        CleaningService s = catalog.get(id);
        ServiceForm f = new ServiceForm();
        f.setId(s.getId());
        f.setName(s.getName());
        f.setType(s.getType());
        f.setPrice(s.getPrice());
        f.setDuration(s.getDuration());
        f.setDescription(s.getDescription());
        f.setCustom(s.isCustom());
        model.addAttribute("form", f);
        model.addAttribute("title", "Редактирование услуги");
        return "services/form";
    }

    /** Сохранение услуги (создание или обновление). */
    @PostMapping("/services")
    public String saveService(@Valid @ModelAttribute("form") ServiceForm form, BindingResult result,
                              Model model, RedirectAttributes ra) {
        if (result.hasErrors()) {
            model.addAttribute("title", form.getId() == null ? "Новая услуга" : "Редактирование услуги");
            return "services/form";
        }
        try {
            catalog.save(form);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("title", form.getId() == null ? "Новая услуга" : "Редактирование услуги");
            return "services/form";
        }
        ra.addFlashAttribute("success", "Услуга сохранена.");
        return "redirect:/services";
    }

    /** Удаление услуги. */
    @PostMapping("/services/{id}/delete")
    public String deleteService(@PathVariable Long id, RedirectAttributes ra) {
        catalog.delete(id);
        ra.addFlashAttribute("success", "Услуга удалена.");
        return "redirect:/services";
    }

    // ------------------------------------------------------------ пользователи

    /** Таблица пользователей с поиском и сортировкой. */
    @GetMapping("/users")
    public String users(@RequestParam(required = false) String q,
                        @RequestParam(defaultValue = "username") String sort,
                        @RequestParam(defaultValue = "asc") String dir,
                        Authentication auth, Model model) {
        model.addAttribute("users", userService.searchUsers(q, sort, dir));
        model.addAttribute("roles", List.of(Role.CLIENT, Role.MANAGER, Role.ADMIN));
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        model.addAttribute("me", auth.getName());
        return "admin/users";
    }

    /** Форма создания пользователя. */
    @GetMapping("/users/new")
    public String newUser(Model model) {
        model.addAttribute("form", new AdminUserForm());
        model.addAttribute("roles", List.of(Role.CLIENT, Role.MANAGER, Role.ADMIN));
        return "admin/user-form";
    }

    /** Создание пользователя. */
    @PostMapping("/users")
    public String createUser(@Valid @ModelAttribute("form") AdminUserForm form, BindingResult result,
                             Model model, RedirectAttributes ra) {
        model.addAttribute("roles", List.of(Role.CLIENT, Role.MANAGER, Role.ADMIN));
        if (result.hasErrors()) {
            return "admin/user-form";
        }
        try {
            userService.createByAdmin(form);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "admin/user-form";
        }
        ra.addFlashAttribute("success", "Пользователь создан.");
        return "redirect:/admin/users";
    }

    /** Смена роли пользователя. */
    @PostMapping("/users/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam String role, Authentication auth, RedirectAttributes ra) {
        userService.changeRole(id, role, auth.getName());
        ra.addFlashAttribute("success", "Роль изменена.");
        return "redirect:/admin/users";
    }

    /** Включение или отключение учётной записи. */
    @PostMapping("/users/{id}/toggle")
    public String toggle(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        userService.toggleEnabled(id, auth.getName());
        ra.addFlashAttribute("success", "Статус учётной записи изменён.");
        return "redirect:/admin/users";
    }

    /** Удаление пользователя. */
    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        userService.delete(id, auth.getName());
        ra.addFlashAttribute("success", "Пользователь удалён.");
        return "redirect:/admin/users";
    }

    // ------------------------------------------------------------ заказы
}
