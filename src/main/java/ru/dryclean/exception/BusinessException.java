package ru.dryclean.exception;

/**
 * Нарушение бизнес-правила (некорректный ввод, недопустимый переход статуса и т. п.).
 * Сообщение показывается пользователю.
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
