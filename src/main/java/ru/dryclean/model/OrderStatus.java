package ru.dryclean.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Статус заказа в жизненном цикле обработки.
 */
public enum OrderStatus {
    NEW("Новый"),
    ACCEPTED("Принят"),
    IN_PROGRESS("В работе"),
    READY("Готов к выдаче"),
    COMPLETED("Завершён"),
    CANCELLED("Отменён");

    private final String title;

    OrderStatus(String title) {
        this.title = title;
    }

    /** @return название статуса на русском языке */
    public String getTitle() {
        return title;
    }

    /** @return CSS-класс для отображения статуса */
    public String getCss() {
        return name().toLowerCase().replace('_', '-');
    }

    /**
     * Возвращает множество статусов, в которые допустим переход из текущего.
     *
     * @return допустимые следующие статусы
     */
    public Set<OrderStatus> allowedNext() {
        switch (this) {
            case NEW:
                return EnumSet.of(ACCEPTED, CANCELLED);
            case ACCEPTED:
                return EnumSet.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS:
                return EnumSet.of(READY);
            case READY:
                return EnumSet.of(COMPLETED);
            default:
                return EnumSet.noneOf(OrderStatus.class);
        }
    }

    /**
     * Проверяет допустимость перехода.
     *
     * @param next целевой статус
     * @return {@code true}, если переход разрешён
     */
    public boolean canMoveTo(OrderStatus next) {
        return allowedNext().contains(next);
    }
}
