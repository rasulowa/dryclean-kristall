package ru.dryclean.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.repository.ClientRepository;
import ru.dryclean.repository.OrderItemRepository;
import ru.dryclean.repository.OrderRepository;
import ru.dryclean.repository.UserRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    @Mock private UserRepository users;
    @Mock private ClientRepository clients;
    @Mock private OrderRepository orders;
    @Mock private OrderItemRepository items;

    @Test
    void collectBuildsStatisticsAndFillsMissingStatusesWithZero() {
        StatsService service = new StatsService(users, clients, orders, items);

        when(users.count()).thenReturn(12L);
        when(clients.count()).thenReturn(8L);
        when(orders.count()).thenReturn(20L);
        when(orders.countGroupedByStatus()).thenReturn(List.<Object[]>of(
                new Object[]{OrderStatus.NEW, 4L},
                new Object[]{OrderStatus.READY, 2L}
        ));
        when(orders.averageTotal(OrderStatus.CANCELLED)).thenReturn(750.5);
        when(orders.averageDuration(OrderStatus.CANCELLED)).thenReturn(3.0);
        when(orders.revenue(any())).thenReturn(new BigDecimal("15000.00"));
        when(items.topServices(OrderStatus.CANCELLED)).thenReturn(List.<Object[]>of(
                new Object[]{"Химчистка одежды", 15L}
        ));

        StatsService.Stats result = service.collect();

        assertEquals(12L, result.users());
        assertEquals(8L, result.clients());
        assertEquals(20L, result.orders());
        assertEquals(750.5, result.avgPrice());
        assertEquals(3.0, result.avgDuration());
        assertEquals(0, new BigDecimal("15000.00").compareTo(result.revenue()));
        assertEquals(4L, result.byStatus().get(OrderStatus.NEW));
        assertEquals(0L, result.byStatus().get(OrderStatus.CANCELLED));
        assertEquals("Химчистка одежды", result.top().get(0).name());
        assertEquals(15L, result.top().get(0).quantity());
    }

    @Test
    void collectUsesZeroWhenAverageValuesAndRevenueAreMissing() {
        StatsService service = new StatsService(users, clients, orders, items);

        when(users.count()).thenReturn(0L);
        when(clients.count()).thenReturn(0L);
        when(orders.count()).thenReturn(0L);
        when(orders.countGroupedByStatus()).thenReturn(List.of());
        when(orders.averageTotal(OrderStatus.CANCELLED)).thenReturn(null);
        when(orders.averageDuration(OrderStatus.CANCELLED)).thenReturn(null);
        when(orders.revenue(any())).thenReturn(null);
        when(items.topServices(OrderStatus.CANCELLED)).thenReturn(List.of());

        StatsService.Stats result = service.collect();

        assertEquals(0.0, result.avgPrice());
        assertEquals(0.0, result.avgDuration());
        assertEquals(BigDecimal.ZERO, result.revenue());
        assertTrue(result.top().isEmpty());
    }
}
