package ru.dryclean.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.dryclean.dto.OrderForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.exception.ResourceNotFoundException;
import ru.dryclean.model.CleaningService;
import ru.dryclean.model.Client;
import ru.dryclean.model.Order;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.repository.OrderRepository;
import ru.dryclean.repository.ServiceRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orders;

    @Mock
    private ServiceRepository services;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orders, services);
    }

    @Test
    void createStandardOrderCalculatesTotalAndDuration() {
        Client client = new Client();
        client.setId(1L);

        CleaningService cleaning = new CleaningService();
        cleaning.setId(10L);
        cleaning.setName("Химчистка пальто");
        cleaning.setPrice(new BigDecimal("500.00"));
        cleaning.setDuration(3);

        OrderForm form = formWithItem(10L, 2);
        when(services.findById(10L)).thenReturn(Optional.of(cleaning));
        when(orders.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.create(client, form);

        assertSame(client, result.getClient());
        assertEquals(OrderStatus.NEW, result.getStatus());
        assertEquals(0, new BigDecimal("1000.00").compareTo(result.getTotalPrice()));
        assertEquals(3, result.getMaxDuration());
        assertEquals(1, result.getItems().size());
        assertEquals(2, result.getItems().get(0).getQuantity());
        verify(orders).save(any(Order.class));
    }

    @Test
    void createRejectsEmptyOrder() {
        OrderForm form = new OrderForm();
        form.setItems(List.of());

        assertThrows(BusinessException.class,
                () -> orderService.create(new Client(), form));
        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void createRejectsZeroQuantity() {
        OrderForm form = formWithItem(10L, 0);

        assertThrows(BusinessException.class,
                () -> orderService.create(new Client(), form));
        verify(services, never()).findById(any());
        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void createCustomOrderRequiresDetailedComment() {
        CleaningService custom = new CleaningService();
        custom.setId(20L);
        custom.setName("Индивидуальная услуга");
        custom.setCustom(true);

        OrderForm form = formWithItem(20L, 1);
        form.setComment("Коротко");
        when(services.findById(20L)).thenReturn(Optional.of(custom));

        assertThrows(BusinessException.class,
                () -> orderService.create(new Client(), form));
        verify(orders, never()).save(any(Order.class));
    }

    @Test
    void clientCannotReadAnotherClientsOrder() {
        Client owner = new Client();
        owner.setId(1L);
        Client anotherClient = new Client();
        anotherClient.setId(2L);

        Order order = new Order();
        order.setId(100L);
        order.setClient(owner);
        when(orders.findById(100L)).thenReturn(Optional.of(order));

        assertThrows(ResourceNotFoundException.class,
                () -> orderService.getForClient(100L, anotherClient));
    }

    private OrderForm formWithItem(Long serviceId, int quantity) {
        OrderForm.ItemForm item = new OrderForm.ItemForm();
        item.setServiceId(serviceId);
        item.setQuantity(quantity);
        OrderForm form = new OrderForm();
        form.setItems(List.of(item));
        return form;
    }
}
