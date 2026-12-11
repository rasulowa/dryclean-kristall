package ru.dryclean.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Позиция заказа: услуга, количество изделий, стоимость и срок позиции.
 * Для индивидуальной услуги цена и срок пусты, пока их не назначит менеджер.
 */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private Order parentOrder;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "service_id")
    private CleaningService service;

    @Column(nullable = false)
    private int quantity;

    /** Стоимость всей позиции (цена услуги × количество). */
    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    /** Срок выполнения позиции, дней. */
    private Integer duration;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Order getParentOrder() { return parentOrder; }
    public void setParentOrder(Order parentOrder) { this.parentOrder = parentOrder; }
    public CleaningService getService() { return service; }
    public void setService(CleaningService service) { this.service = service; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getDuration() { return duration; }
    public void setDuration(Integer duration) { this.duration = duration; }
}
