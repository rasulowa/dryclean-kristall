package ru.dryclean.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Заказ клиента химчистки.
 */
@Entity(name = "CustomerOrder")
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "client_id")
    private Client client;

    @OneToMany(mappedBy = "parentOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "total_price", precision = 10, scale = 2)
    private BigDecimal totalPrice = BigDecimal.ZERO;

    /** Максимальный срок среди позиций, дней. */
    @Column(name = "max_duration")
    private Integer maxDuration;

    @Column(length = 2000)
    private String comment;

    @Column(name = "manager_comment", length = 2000)
    private String managerComment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.NEW;

    @Enumerated(EnumType.STRING)
    @Column(name = "agreement_status", nullable = false, length = 20)
    private AgreementStatus agreementStatus = AgreementStatus.NOT_REQUIRED;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(nullable = false)
    private boolean issued;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Дата и время оплаты (для чека). */
    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    /** Способ оплаты, например «Банковская карта •••• 4242». */
    @Column(name = "payment_method", length = 80)
    private String paymentMethod;

    /**
     * Добавляет позицию и устанавливает обратную связь.
     *
     * @param item позиция заказа
     */
    public void addItem(OrderItem item) {
        item.setParentOrder(this);
        items.add(item);
    }

    /** @return {@code true}, если в заказе есть индивидуальная услуга */
    public boolean hasCustomItems() {
        return items.stream().anyMatch(i -> i.getService().isCustom());
    }

    /** @return номер чека вида Ч-20261209-000012 или null, если заказ не оплачивался */
    public String getReceiptNumber() {
        if (paidAt == null || id == null) {
            return null;
        }
        return String.format("Ч-%tY%<tm%<td-%06d", paidAt, id);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Client getClient() { return client; }
    public void setClient(Client client) { this.client = client; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public Integer getMaxDuration() { return maxDuration; }
    public void setMaxDuration(Integer maxDuration) { this.maxDuration = maxDuration; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getManagerComment() { return managerComment; }
    public void setManagerComment(String managerComment) { this.managerComment = managerComment; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public AgreementStatus getAgreementStatus() { return agreementStatus; }
    public void setAgreementStatus(AgreementStatus agreementStatus) { this.agreementStatus = agreementStatus; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public boolean isIssued() { return issued; }
    public void setIssued(boolean issued) { this.issued = issued; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
