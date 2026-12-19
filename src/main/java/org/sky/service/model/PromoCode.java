package org.sky.service.model;

import lombok.Getter;
import lombok.ToString;
import org.sky.service.exception.InvalidPromoCodeException;

import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Промокод на скидку с ограниченным сроком действия.
 */
@Getter
@ToString
public class PromoCode {
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");

    private final String code;
    private final double discountPercent;
    private final LocalDate expirationDate;

    public PromoCode(String code, double discountPercent, LocalDate expirationDate) {
        if (code == null || !CODE_PATTERN.matcher(code).matches()) {
            throw new InvalidPromoCodeException(
                    "Некорректный промокод \"" + code + "\": код не может быть пустым или содержать пробелы и спецсимволы!");
        }
        if (discountPercent < 0 || discountPercent > 100) {
            throw new InvalidPromoCodeException(
                    "Скидка промокода должна быть в диапазоне от 0 до 100%! Передано: " + discountPercent);
        }
        if (expirationDate == null) {
            throw new InvalidPromoCodeException("Дата истечения срока действия промокода не может быть null!");
        }
        this.code = code.toUpperCase();
        this.discountPercent = discountPercent;
        this.expirationDate = expirationDate;
    }

    public PromoCode(String code, double discountPercent) {
        this(code, discountPercent, LocalDate.now().plusMonths(1));
    }

    public boolean isExpired() {
        return expirationDate.isBefore(LocalDate.now());
    }
}
