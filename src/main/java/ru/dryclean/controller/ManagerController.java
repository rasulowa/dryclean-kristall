package ru.dryclean.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.dryclean.dto.ProposalForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.model.Client;
import ru.dryclean.model.Order;
import ru.dryclean.model.OrderItem;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.model.PaymentStatus;
import ru.dryclean.service.OrderService;
import ru.dryclean.service.UserService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Рабочее место менеджера: заказы, клиенты, согласование условий, смена статусов.
 */
@Controller
@RequestMapping("/manager")
public class ManagerController {

    private final OrderService orderService;
    private final UserService userService;

    public ManagerController(OrderService orderService, UserService userService) {
        this.orderService = orderService;
        this.userService = userService;
    }

    /** Все заказы с фильтрацией по сложному критерию и сортировкой. */
    @GetMapping("/orders")
    public String orders(@RequestParam(required = false) String q,
                         @RequestParam(required = false) OrderStatus status,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                         @RequestParam(defaultValue = "date") String sort,
                         @RequestParam(defaultValue = "desc") String dir,
                         Model model) {
        List<Order> list = orderService.search(q, status, from, to, null, sort, dir);
        model.addAttribute("orders", list);
        var counts = orderService.countsByStatus();
        model.addAttribute("counts", counts);
        model.addAttribute("total", counts.values().stream().mapToLong(Long::longValue).sum());
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("q", q);
        model.addAttribute("status", status);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        return "manager/orders";
    }

    /** Форма назначения стоимости и срока индивидуальным работам. */
    @GetMapping("/orders/{id}/propose")
    public String proposeForm(@PathVariable Long id, Model model) {
        Order order = orderService.get(id);
        if (order.getStatus() != OrderStatus.NEW || !order.hasCustomItems()) {
            throw new BusinessException("Для этого заказа назначать индивидуальные условия не требуется");
        }
        ProposalForm form = new ProposalForm();
        form.setManagerComment(order.getManagerComment());
        for (OrderItem i : order.getItems()) {
            if (i.getService().isCustom()) {
                ProposalForm.ItemTerms t = new ProposalForm.ItemTerms();
                t.setItemId(i.getId());
                t.setPrice(i.getPrice());
                t.setDuration(i.getDuration());
                form.getItems().add(t);
            }
        }
        Map<Long, OrderItem> byId = new LinkedHashMap<>();
        for (OrderItem i : order.getItems()) {
            byId.put(i.getId(), i);
        }
        model.addAttribute("order", order);
        model.addAttribute("form", form);
        model.addAttribute("itemsById", byId);
        return "manager/propose";
    }

    /** Отправка согласованных условий клиенту. */
    @PostMapping("/orders/{id}/propose")
    public String propose(@PathVariable Long id, @ModelAttribute("form") ProposalForm form, RedirectAttributes ra) {
        orderService.proposeTerms(id, form);
        ra.addFlashAttribute("success", "Условия отправлены клиенту на подтверждение.");
        return "redirect:/orders/" + id;
    }

    /** Изменение статуса заказа: accept, start, ready, cancel, pay, issue. */
    @PostMapping("/orders/{id}/action")
    public String action(@PathVariable Long id, @RequestParam String action,
                         @RequestParam(required = false) String back, RedirectAttributes ra) {
        String message;
        switch (action) {
            case "accept":
                orderService.accept(id);
                message = "Заказ принят.";
                break;
            case "start":
                orderService.start(id);
                message = "Заказ передан в работу.";
                break;
            case "ready":
                orderService.ready(id);
                message = "Заказ готов к выдаче.";
                break;
            case "cancel":
                orderService.cancel(id);
                message = "Заказ отменён.";
                break;
            case "pay":
                orderService.pay(id, "Оплата на месте (приём менеджером)");
                message = "Оплата подтверждена.";
                break;
            case "issue":
                orderService.issue(id);
                message = "Выдача подтверждена.";
                break;
            default:
                throw new BusinessException("Неизвестное действие");
        }
        ra.addFlashAttribute("success", message + " Заказ № " + id + ".");
        return "list".equals(back) ? "redirect:/manager/orders" : "redirect:/orders/" + id;
    }

    /** Удаление заказа (менеджер и администратор). */
    @PostMapping("/orders/{id}/delete")
    public String deleteOrder(@PathVariable Long id, RedirectAttributes ra) {
        orderService.delete(id);
        ra.addFlashAttribute("success", "Заказ № " + id + " удалён.");
        return "redirect:/manager/orders";
    }

    /** Карточка клиента со всеми его заказами. */
    @GetMapping("/clients/{id}")
    public String client(@PathVariable Long id, Model model) {
        Client client = userService.getClient(id);
        List<Order> list = orderService.search(null, null, null, null, client, "date", "desc");
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal sum = BigDecimal.ZERO;
        for (Order o : list) {
            if (o.getStatus() != OrderStatus.CANCELLED && o.getTotalPrice() != null) {
                sum = sum.add(o.getTotalPrice());
            }
            if (o.getPaymentStatus() == PaymentStatus.PAID && o.getTotalPrice() != null) {
                paid = paid.add(o.getTotalPrice());
            }
        }
        model.addAttribute("client", client);
        model.addAttribute("orders", list);
        model.addAttribute("sum", sum);
        model.addAttribute("paid", paid);
        return "manager/client";
    }

    /** Список клиентов с поиском и сортировкой. */
    @GetMapping("/clients")
    public String clients(@RequestParam(required = false) String q,
                          @RequestParam(defaultValue = "name") String sort,
                          @RequestParam(defaultValue = "asc") String dir,
                          Model model) {
        List<Client> list = userService.searchClients(q, sort, dir);
        Map<Long, Long> counts = new LinkedHashMap<>();
        for (Client c : list) {
            counts.put(c.getId(), userService.ordersCount(c));
        }
        model.addAttribute("clients", list);
        model.addAttribute("counts", counts);
        model.addAttribute("q", q);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        return "manager/clients";
    }
}
