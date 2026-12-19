package org.sky.service.exception;

/**
 * Непроверяемое исключение (Unchecked): ошибка валидации параметров подписки.
 * Наследуется от RuntimeException — компилятор не требует обязательного try-catch.
 */
public class InvalidSubscriptionException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidSubscriptionException(String message) {
        super(message);
    }

    public InvalidSubscriptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
