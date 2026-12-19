package org.sky.service.model;

import lombok.Builder;
import lombok.Getter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Абстрактный базовый класс аренды фургона (вариант 8 — грузовой каршеринг).
 * Хранит динамические коллекции услуг грузчиков и промокодов (ArrayList).
 */
@Getter
@ToString
@SuperBuilder
public abstract class Van {
    public static final String SIZE_SMALL = "Малый фургон";
    public static final String SIZE_MEDIUM = "Средний фургон";
    public static final String SIZE_LARGE = "Большая фура";

    private static final String DEFAULT_SIZE = SIZE_SMALL;
    private static final double SMALL_PRICE_MULTIPLIER = 1.0;
    private static final double MEDIUM_PRICE_MULTIPLIER = 1.35;
    private static final double LARGE_PRICE_MULTIPLIER = 1.80;
    private static final int DEFAULT_LOADER_HOURS = 1;

    private final String ownerName;
    private final String model;
    private final double basePrice;
    private final String size;
    private double balance;

    @Builder.Default
    private int loaderHours = DEFAULT_LOADER_HOURS;

    @Builder.Default
    private final List<LoaderService> appliedLoaders = new ArrayList<>();

    @Builder.Default
    private final List<PromoCode> appliedPromos = new ArrayList<>();

    protected Van(VanBuilder<?, ?> builder) {
        this(builder.ownerName, builder.model, builder.basePrice, builder.size, builder.balance);
        if (builder.loaderHours$set) {
            this.loaderHours = builder.loaderHours$value;
        }
        if (builder.appliedLoaders$set && builder.appliedLoaders$value != null) {
            this.appliedLoaders.addAll(builder.appliedLoaders$value);
        }
        if (builder.appliedPromos$set && builder.appliedPromos$value != null) {
            this.appliedPromos.addAll(builder.appliedPromos$value);
        }
    }

    protected Van(String ownerName, String model, double basePrice, String size, double balance) {
        if (!Double.isFinite(basePrice) || basePrice <= 0) {
            throw new InvalidSubscriptionException(
                    "Базовая стоимость аренды должна быть больше нуля! Передано: " + basePrice);
        }
        if (ownerName == null || ownerName.isBlank()) {
            throw new InvalidSubscriptionException("Имя владельца заказа не может быть пустым!");
        }
        if (model == null || model.isBlank()) {
            throw new InvalidSubscriptionException("Модель фургона не может быть пустой!");
        }
        if (size == null || size.isBlank()) {
            throw new InvalidSubscriptionException("Размер фургона не может быть пустым!");
        }
        if (!size.equals(SIZE_SMALL) && !size.equals(SIZE_MEDIUM) && !size.equals(SIZE_LARGE)) {
            throw new InvalidSubscriptionException("Неизвестный размер фургона: \"" + size + "\"!");
        }
        if (!Double.isFinite(balance) || balance < 0) {
            throw new InvalidSubscriptionException(
                    "Начальный баланс не может быть отрицательным! Передано: " + balance);
        }
        this.ownerName = ownerName;
        this.model = model;
        this.basePrice = basePrice;
        this.size = size;
        this.balance = balance;
        this.loaderHours = DEFAULT_LOADER_HOURS;
        this.appliedLoaders = new ArrayList<>();
        this.appliedPromos = new ArrayList<>();
    }

    protected Van(String ownerName, String model, double basePrice, double balance) {
        this(ownerName, model, basePrice, DEFAULT_SIZE, balance);
    }

    public void addLoader(LoaderService loader) {
        if (loader == null) {
            throw new IllegalArgumentException("Нельзя добавить пустую услугу грузчика (null)!");
        }
        this.appliedLoaders.add(loader);
    }

    public void addLoader(LoaderService loader, int hours) {
        if (hours <= 0) {
            throw new IllegalArgumentException(
                    "Количество часов работы грузчиков должно быть больше нуля! Передано: " + hours);
        }
        this.loaderHours = hours;
        addLoader(loader);
    }

    public void addPromo(PromoCode promo) {
        if (promo == null) {
            throw new IllegalArgumentException("Нельзя добавить пустой промокод (null)!");
        }
        this.appliedPromos.add(promo);
    }

    protected double calculateBaseRentalPrice() {
        return basePrice * getPriceMultiplier(size);
    }

    private static double getPriceMultiplier(String size) {
        return switch (size) {
            case SIZE_SMALL -> SMALL_PRICE_MULTIPLIER;
            case SIZE_MEDIUM -> MEDIUM_PRICE_MULTIPLIER;
            case SIZE_LARGE -> LARGE_PRICE_MULTIPLIER;
            default -> {
                System.out.println("[WARNING] Администратору: неизвестный размер фургона '"
                        + size + "'. Применен множитель 1.0.");
                yield SMALL_PRICE_MULTIPLIER;
            }
        };
    }

    protected double sumLoadersPrice() {
        double hourlyTotal = 0.0;
        for (LoaderService loader : appliedLoaders) {
            hourlyTotal += loader.getHourlyRate();
        }
        return hourlyTotal * loaderHours;
    }

    protected double applyPromoDiscounts(double price) throws PromoCodeExpiredException {
        double discountedPrice = price;
        for (PromoCode promo : appliedPromos) {
            if (promo.isExpired()) {
                throw new PromoCodeExpiredException(
                        "Промокод " + promo.getCode() + " истек " + promo.getExpirationDate() + "!");
            }
            discountedPrice *= (1.0 - promo.getDiscountPercent() / 100.0);
        }
        return discountedPrice;
    }

    public double getAvailableFunds() {
        return balance;
    }

    public void writeOff(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException(
                    "Сумма списания должна быть неотрицательным числом! Передано: " + amount);
        }
        this.balance -= amount;
    }

    public void topUpBalance(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Сумма пополнения должна быть больше нуля!");
        }
        this.balance += amount;
    }

    public List<LoaderService> getAppliedLoaders() {
        return Collections.unmodifiableList(appliedLoaders);
    }

    public List<PromoCode> getAppliedPromos() {
        return Collections.unmodifiableList(appliedPromos);
    }

    public abstract double calculateBillingPrice() throws PromoCodeExpiredException;
}
