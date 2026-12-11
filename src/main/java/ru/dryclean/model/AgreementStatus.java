package ru.dryclean.model;

/**
 * Статус согласования стоимости и срока индивидуального заказа.
 */
public enum AgreementStatus {
    NOT_REQUIRED("Не требуется"),
    PENDING_MANAGER("Ожидает оценки менеджера"),
    PROPOSED("Условия предложены клиенту"),
    CONFIRMED("Согласовано с клиентом");

    private final String title;

    AgreementStatus(String title) {
        this.title = title;
    }

    /** @return название на русском языке */
    public String getTitle() {
        return title;
    }
}
