package ru.dryclean.api;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.OrderForm;
import ru.dryclean.model.Order;
import ru.dryclean.service.CatalogService;
import ru.dryclean.service.OrderService;
import ru.dryclean.service.PriceCalculator;
import ru.dryclean.service.StatsService;
import ru.dryclean.service.UserService;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * RESTful API сервера. Используется клиентской частью (JavaScript) и доступно только после аутентификации.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    /** Услуга в формате JSON. */
    public record ServiceDto(Long id, String name, String type, BigDecimal price, Integer duration, boolean custom) {
    }

    /** Краткие сведения о заказе в формате JSON. */
    public record OrderDto(Long id, String status, String payment, BigDecimal totalPrice, Integer maxDuration) {
    }

    private final CatalogService catalog;
    private final OrderService orderService;
    private final StatsService stats;
    private final UserService userService;

    public ApiController(CatalogService catalog, OrderService orderService, StatsService stats, UserService userService) {
        this.catalog = catalog;
        this.orderService = orderService;
        this.stats = stats;
        this.userService = userService;
    }

    /** GET /api/services — список услуг. */
    @GetMapping("/services")
    public List<ServiceDto> services() {
        return catalog.all().stream()
                .map(s -> new ServiceDto(s.getId(), s.getName(), s.getType(), s.getPrice(), s.getDuration(), s.isCustom()))
                .collect(Collectors.toList());
    }

    /** POST /api/orders/calculate — расчёт стоимости и срока по выбранным позициям. */
    @PostMapping("/orders/calculate")
    public PriceCalculator.Result calculate(@RequestBody OrderForm form) {
        return orderService.calculate(form.getItems());
    }

    /** GET /api/orders — заказы текущего клиента. */
    @GetMapping("/orders")
    public List<OrderDto> myOrders(Authentication auth) {
        var client = userService.clientOf(auth.getName());
        List<Order> list = orderService.search(null, null, null, null, client, "date", "desc");
        return list.stream()
                .map(o -> new OrderDto(o.getId(), o.getStatus().name(), o.getPaymentStatus().name(),
                        o.getTotalPrice(), o.getMaxDuration()))
                .collect(Collectors.toList());
    }

    /** GET /api/stats — статистика (менеджер и администратор). */
    @GetMapping("/stats")
    public StatsService.Stats stats() {
        return stats.collect();
    }
}
