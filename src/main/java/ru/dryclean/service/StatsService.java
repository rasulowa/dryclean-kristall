package ru.dryclean.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.model.PaymentStatus;
import ru.dryclean.repository.ClientRepository;
import ru.dryclean.repository.OrderItemRepository;
import ru.dryclean.repository.OrderRepository;
import ru.dryclean.repository.UserRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Статистические функции: количество пользователей, средние значения, распределение по статусам.
 */
@Service
public class StatsService {

    /** Популярная услуга: название и количество изделий. */
    public record TopService(String name, long quantity) {
    }

    /** Набор статистических показателей. */
    public record Stats(long users, long clients, long orders, double avgPrice, double avgDuration,
                        BigDecimal revenue, Map<OrderStatus, Long> byStatus, long maxByStatus,
                        List<TopService> top) {

        /** @return верхняя граница шкалы гистограммы: ближайшее число, кратное 4 (минимум 4) */
        public long scaleMax() {
            return Math.max(4, ((maxByStatus + 3) / 4) * 4);
        }

        /** @return подписи оси Y сверху вниз (5 отметок, включая 0) */
        public List<Long> ticks() {
            long step = scaleMax() / 4;
            List<Long> list = new ArrayList<>();
            for (int i = 4; i >= 0; i--) {
                list.add(step * i);
            }
            return list;
        }
    }

    private final UserRepository users;
    private final ClientRepository clients;
    private final OrderRepository orders;
    private final OrderItemRepository items;

    public StatsService(UserRepository users, ClientRepository clients, OrderRepository orders, OrderItemRepository items) {
        this.users = users;
        this.clients = clients;
        this.orders = orders;
        this.items = items;
    }

    /**
     * Собирает статистику.
     *
     * @return показатели
     */
    @Transactional(readOnly = true)
    public Stats collect() {
        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) {
            byStatus.put(s, 0L);
        }
        for (Object[] row : orders.countGroupedByStatus()) {
            byStatus.put((OrderStatus) row[0], ((Number) row[1]).longValue());
        }
        long max = byStatus.values().stream().mapToLong(Long::longValue).max().orElse(0);
        Double avgPrice = orders.averageTotal(OrderStatus.CANCELLED);
        Double avgDuration = orders.averageDuration(OrderStatus.CANCELLED);
        BigDecimal revenue = orders.revenue(PaymentStatus.PAID);
        List<TopService> top = new ArrayList<>();
        for (Object[] row : items.topServices(OrderStatus.CANCELLED)) {
            if (top.size() >= 5) {
                break;
            }
            top.add(new TopService((String) row[0], ((Number) row[1]).longValue()));
        }
        return new Stats(users.count(), clients.count(), orders.count(),
                avgPrice == null ? 0 : avgPrice, avgDuration == null ? 0 : avgDuration,
                revenue == null ? BigDecimal.ZERO : revenue, byStatus, max, top);
    }
}
