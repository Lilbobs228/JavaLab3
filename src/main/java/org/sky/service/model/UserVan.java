package org.sky.service.model;

import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.sky.service.exception.PromoCodeExpiredException;

/**
 * Аренда фургона физическим лицом: базовая цена с коэффициентом размера,
 * услуги грузчиков и скидки по промокодам.
 */
@ToString(callSuper = true)
@SuperBuilder
public class UserVan extends Van {

    public UserVan(String ownerName, String model, double basePrice, String size, double balance) {
        super(ownerName, model, basePrice, size, balance);
    }

    public UserVan(String ownerName, String model, double basePrice, double balance) {
        super(ownerName, model, basePrice, balance);
    }

    public UserVan(String ownerName, String model, double basePrice) {
        this(ownerName, model, basePrice, 0.0);
    }

    @Override
    public double calculateBillingPrice() throws PromoCodeExpiredException {
        double totalPrice = calculateBaseRentalPrice() + sumLoadersPrice();
        totalPrice = applyPromoDiscounts(totalPrice);
        return Math.round(totalPrice * 100.0) / 100.0;
    }
}
