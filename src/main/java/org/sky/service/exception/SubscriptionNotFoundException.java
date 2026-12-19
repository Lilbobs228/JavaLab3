package org.sky.service.exception;

/**
 * Проверяемое исключение (Checked): подписка с указанным Email не найдена в базе данных.
 * Наследуется от Exception — вызывающий код обязан обработать или пробросить исключение.
 */
public class SubscriptionNotFoundException extends Exception {
    private static final long serialVersionUID = 1L;

    public SubscriptionNotFoundException(String message) {
        super(message);
    }

    public SubscriptionNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
