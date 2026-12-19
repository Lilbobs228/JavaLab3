package org.sky.service.model;

import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;

/**
 * Корпоративная аренда фургонов: стоимость зависит от размера фургона,
 * количества единиц техники в заказе, услуг грузчиков и корпоративной скидки.
 */
@Getter
@ToString(callSuper = true)
@SuperBuilder
public class CorporateVan extends Van {
    private final int activeLicensesCount;
    private final double discountRate;
    private double creditLimit;

    protected CorporateVan(CorporateVanBuilder<?, ?> builder) {
        super(builder);
        validateCorporateFields(builder.activeLicensesCount, builder.discountRate, builder.creditLimit);
        this.activeLicensesCount = builder.activeLicensesCount;
        this.discountRate = builder.discountRate;
        this.creditLimit = builder.creditLimit;
    }

    public CorporateVan(String ownerName, String model, double basePrice, String size,
                        int activeLicensesCount, double discountRate, double balance, double creditLimit) {
        super(ownerName, model, basePrice, size, balance);
        validateCorporateFields(activeLicensesCount, discountRate, creditLimit);
        this.activeLicensesCount = activeLicensesCount;
        this.discountRate = discountRate;
        this.creditLimit = creditLimit;
    }

    private static void validateCorporateFields(int activeLicensesCount, double discountRate, double creditLimit) {
        if (activeLicensesCount < 1) {
            throw new InvalidSubscriptionException(
                    "Количество фургонов в корпоративном заказе должно быть не меньше 1! Передано: "
                            + activeLicensesCount);
        }
        if (!Double.isFinite(discountRate) || discountRate < 0 || discountRate >= 1) {
            throw new InvalidSubscriptionException(
                    "Корпоративная скидка должна быть в диапазоне от 0.0 до 1.0! Передано: " + discountRate);
        }
        if (!Double.isFinite(creditLimit) || creditLimit < 0) {
            throw new InvalidSubscriptionException(
                    "Кредитный лимит не может быть отрицательным! Передано: " + creditLimit);
        }
    }

    public CorporateVan(String ownerName, String model, double basePrice, String size, int activeLicensesCount) {
        this(ownerName, model, basePrice, size, activeLicensesCount, 0.0, 0.0, 0.0);
    }

    @Override
    public double calculateBillingPrice() throws PromoCodeExpiredException {
        double totalPrice = (calculateBaseRentalPrice() * activeLicensesCount) + sumLoadersPrice();
        totalPrice *= (1.0 - discountRate);
        totalPrice = applyPromoDiscounts(totalPrice);
        return Math.round(totalPrice * 100.0) / 100.0;
    }

    @Override
    public double getAvailableFunds() {
        return getBalance() + creditLimit;
    }

    @Override
    public void writeOff(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException(
                    "Сумма списания должна быть неотрицательным числом! Передано: " + amount);
        }
        double fromBalance = Math.min(getBalance(), amount);
        super.writeOff(fromBalance);
        this.creditLimit -= (amount - fromBalance);
    }
}
