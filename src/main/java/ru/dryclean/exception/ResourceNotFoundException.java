package ru.dryclean.exception;

/**
 * Запрошенный объект не найден (или недоступен пользователю).
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
