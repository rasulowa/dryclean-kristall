package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dryclean.model.CleaningService;
import ru.dryclean.model.OrderItem;
import ru.dryclean.model.OrderStatus;

import java.util.List;

/** Доступ к позициям заказов. */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /** Самые востребованные услуги: название и суммарное количество изделий. */
    @Query("select i.service.name, sum(i.quantity) from OrderItem i "
            + "where i.parentOrder.status <> :excluded group by i.service.name order by sum(i.quantity) desc")
    List<Object[]> topServices(@Param("excluded") OrderStatus excluded);

    boolean existsByService(CleaningService service);
}
