package org.sky.service.exception;

/**
 * Непроверяемое исключение (Unchecked): некорректный формат кода или размер скидки промокода.
 */
public class InvalidPromoCodeException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidPromoCodeException(String message) {
        super(message);
    }

    public InvalidPromoCodeException(String message, Throwable cause) {
        super(message, cause);
    }
}
