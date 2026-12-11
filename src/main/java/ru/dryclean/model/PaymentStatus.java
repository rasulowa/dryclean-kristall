package ru.dryclean.model;

/**
 * Статус оплаты заказа.
 */
public enum PaymentStatus {
    UNPAID("Не оплачен"),
    PAID("Оплачен"),
    REFUNDED("Возврат");

    private final String title;

    PaymentStatus(String title) {
        this.title = title;
    }

    /** @return название на русском языке */
    public String getTitle() {
        return title;
    }
}
