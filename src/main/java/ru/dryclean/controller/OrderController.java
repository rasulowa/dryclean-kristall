package ru.dryclean.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.validation.Valid;
import org.springframework.validation.BindingResult;
import ru.dryclean.dto.OrderForm;
import ru.dryclean.dto.PaymentForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.model.Client;
import ru.dryclean.model.Order;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.service.CatalogService;
import ru.dryclean.service.OrderService;
import ru.dryclean.service.UserService;

import java.time.LocalDate;
import java.util.List;

/**
 * Заказы с точки зрения клиента: оформление, просмотр, подтверждение условий, оплата.
 */
@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final CatalogService catalog;
    private final UserService userService;

    public OrderController(OrderService orderService, CatalogService catalog, UserService userService) {
        this.orderService = orderService;
        this.catalog = catalog;
        this.userService = userService;
    }

    /** Список заказов клиента (сотрудники перенаправляются в общий список). */
    @GetMapping
    public String myOrders(Authentication auth,
                           @RequestParam(required = false) OrderStatus status,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                           @RequestParam(defaultValue = "date") String sort,
                           @RequestParam(defaultValue = "desc") String dir,
                           Model model) {
        if (Roles.isStaff(auth)) {
            return "redirect:/manager/orders";
        }
        Client client = userService.clientOf(auth.getName());
        model.addAttribute("orders", orderService.search(null, status, from, to, client, sort, dir));
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("status", status);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        return "orders/my";
    }

    /** Форма нового заказа. */
    @GetMapping("/new")
    public String newOrder(Authentication auth, Model model) {
        if (Roles.isStaff(auth)) {
            throw new BusinessException("Оформлять заказы могут только клиенты");
        }
        model.addAttribute("services", catalog.all());
        model.addAttribute("form", new OrderForm());
        return "orders/new";
    }

    /** Создание заказа. */
    @PostMapping
    public String create(Authentication auth, @ModelAttribute("form") OrderForm form, RedirectAttributes ra) {
        Client client = userService.clientOf(auth.getName());
        Order order = orderService.create(client, form);
        if (OrderService.isPayable(order)) {
            ra.addFlashAttribute("success", "Заказ № " + order.getId() + " оформлен. Оплатите его, чтобы мы приняли заказ в работу.");
            return "redirect:/orders/" + order.getId() + "/pay";
        }
        ra.addFlashAttribute("success", "Заказ № " + order.getId() + " создан. Менеджер оценит работу и предложит стоимость и срок.");
        return "redirect:/orders/" + order.getId();
    }

    /** Карточка заказа: клиент видит только свои заказы, сотрудники — любые. */
    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Authentication auth, Model model) {
        Order order = Roles.isStaff(auth)
                ? orderService.get(id)
                : orderService.getForClient(id, userService.clientOf(auth.getName()));
        model.addAttribute("order", order);
        model.addAttribute("staff", Roles.isStaff(auth));
        model.addAttribute("admin", Roles.isAdmin(auth));
        model.addAttribute("payable", OrderService.isPayable(order));
        model.addAttribute("steps", List.of(OrderStatus.NEW, OrderStatus.ACCEPTED, OrderStatus.IN_PROGRESS,
                OrderStatus.READY, OrderStatus.COMPLETED));
        return "orders/view";
    }

    /** Клиент подтверждает предложенные стоимость и срок. */
    @PostMapping("/{id}/confirm")
    public String confirm(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        orderService.getForClient(id, userService.clientOf(auth.getName()));
        orderService.confirmTerms(id);
        ra.addFlashAttribute("success", "Условия подтверждены. Оплатите заказ, чтобы мы приняли его в работу.");
        return "redirect:/orders/" + id + "/pay";
    }

    /** Клиент отказывается от заказа (только пока заказ новый). */
    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Order order = orderService.getForClient(id, userService.clientOf(auth.getName()));
        if (order.getStatus() != OrderStatus.NEW) {
            throw new BusinessException("Отменить можно только новый заказ. Обратитесь к менеджеру.");
        }
        orderService.cancel(id);
        ra.addFlashAttribute("success", "Заказ отменён.");
        return "redirect:/orders/" + id;
    }

    /** Страница оплаты картой (имитация платёжного шлюза). */
    @GetMapping("/{id}/pay")
    public String payForm(@PathVariable Long id, Authentication auth, Model model) {
        Order order = payableOrder(id, auth);
        model.addAttribute("order", order);
        model.addAttribute("form", new PaymentForm());
        return "orders/pay";
    }

    /** Проверка данных карты и фиксация оплаты. Данные карты не сохраняются. */
    @PostMapping("/{id}/pay")
    public String pay(@PathVariable Long id, Authentication auth,
                      @Valid @ModelAttribute("form") PaymentForm form, BindingResult result,
                      Model model, RedirectAttributes ra) {
        Order order = payableOrder(id, auth);
        if (!result.hasFieldErrors("cardNumber") && !form.isCardNumberValid()) {
            result.rejectValue("cardNumber", "invalid", "Неверный номер карты");
        }
        if (!result.hasFieldErrors("expiry") && !form.isExpiryValid()) {
            result.rejectValue("expiry", "expired", "Срок действия карты истёк");
        }
        if (result.hasErrors()) {
            model.addAttribute("order", order);
            form.setCvc(null);
            return "orders/pay";
        }
        String digits = form.getCardNumber().replace(" ", "");
        orderService.pay(id, "Банковская карта •••• " + digits.substring(digits.length() - 4));
        ra.addFlashAttribute("success", "Оплата прошла успешно. Чек доступен в карточке заказа.");
        return "redirect:/orders/" + id;
    }

    private Order payableOrder(Long id, Authentication auth) {
        if (Roles.isStaff(auth)) {
            throw new BusinessException("Онлайн-оплату выполняет клиент. Сотрудник может принять оплату в карточке заказа.");
        }
        Order order = orderService.getForClient(id, userService.clientOf(auth.getName()));
        if (!OrderService.isPayable(order)) {
            throw new BusinessException("Оплата недоступна: заказ уже оплачен, отменён либо стоимость ещё не согласована");
        }
        return order;
    }

    /** Чек об оплате для печати: клиент видит свой, сотрудники — любой. */
    @GetMapping("/{id}/receipt")
    public String receipt(@PathVariable Long id, Authentication auth, Model model) {
        Order order = Roles.isStaff(auth)
                ? orderService.get(id)
                : orderService.getForClient(id, userService.clientOf(auth.getName()));
        if (order.getPaidAt() == null) {
            throw new BusinessException("Чек формируется после оплаты заказа");
        }
        model.addAttribute("order", order);
        return "orders/receipt";
    }
}
