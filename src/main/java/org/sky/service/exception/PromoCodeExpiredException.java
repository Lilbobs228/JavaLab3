package org.sky.service.exception;

/**
 * Проверяемое исключение (Checked): срок действия промокода истек.
 */
public class PromoCodeExpiredException extends Exception {
    private static final long serialVersionUID = 1L;

    public PromoCodeExpiredException(String message) {
        super(message);
    }

    public PromoCodeExpiredException(String message, Throwable cause) {
        super(message, cause);
    }
}
