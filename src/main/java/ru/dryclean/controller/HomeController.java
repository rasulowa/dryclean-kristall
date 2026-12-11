package ru.dryclean.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.dryclean.model.Client;
import ru.dryclean.model.Order;
import ru.dryclean.service.OrderService;
import ru.dryclean.service.UserService;

import java.util.List;

/**
 * Главная страница; содержимое зависит от роли пользователя.
 */
@Controller
public class HomeController {

    private final OrderService orderService;
    private final UserService userService;

    public HomeController(OrderService orderService, UserService userService) {
        this.orderService = orderService;
        this.userService = userService;
    }

    /** Главная страница (панель клиента или сотрудника). */
    @GetMapping("/")
    public String index(Authentication auth, Model model) {
        if (Roles.isStaff(auth)) {
            model.addAttribute("newOrders", orderService.countNew());
        } else {
            Client client = userService.clientOf(auth.getName());
            List<Order> mine = orderService.search(null, null, null, null, client, "date", "desc");
            model.addAttribute("recent", mine.size() > 3 ? mine.subList(0, 3) : mine);
            model.addAttribute("total", mine.size());
        }
        return "index";
    }
}
