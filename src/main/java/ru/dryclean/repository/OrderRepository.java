package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dryclean.model.Client;
import ru.dryclean.model.Order;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.model.PaymentStatus;

import java.math.BigDecimal;
import java.util.List;

/** Доступ к заказам, в том числе с динамической фильтрацией через Specification. */
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    long countByClient(Client client);

    long countByStatus(OrderStatus status);

    /** Количество заказов по статусам (для гистограммы). */
    @Query("select o.status, count(o) from CustomerOrder o group by o.status")
    List<Object[]> countGroupedByStatus();

    /** Средняя стоимость заказа без учёта отменённых. */
    @Query("select avg(o.totalPrice) from CustomerOrder o where o.status <> :excluded and o.totalPrice > 0")
    Double averageTotal(@Param("excluded") OrderStatus excluded);

    /** Средний срок выполнения заказа в днях без учёта отменённых. */
    @Query("select avg(o.maxDuration) from CustomerOrder o where o.status <> :excluded and o.maxDuration is not null")
    Double averageDuration(@Param("excluded") OrderStatus excluded);

    /** Выручка по оплаченным заказам. */
    @Query("select sum(o.totalPrice) from CustomerOrder o where o.paymentStatus = :paid")
    BigDecimal revenue(@Param("paid") PaymentStatus paid);
}
