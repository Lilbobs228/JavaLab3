package org.sky.service.billing;

import lombok.extern.slf4j.Slf4j;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InsufficientFundsException;
import org.sky.service.exception.InvalidEmailException;
import org.sky.service.exception.PromoCodeExpiredException;
import org.sky.service.exception.SubscriptionNotFoundException;
import org.sky.service.model.Van;
import org.sky.service.service.NotificationService;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Сервисный слой грузового каршеринга. Имитирует базу данных заказов на HashMap (поиск по ключу за O(1)),
 * использует внедренную стратегию NotificationService (DI) и Stream API для аналитики.
 */
@Slf4j
public class VanLogistics {
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static int totalPaymentsCount = 0;
    private static double totalRevenue = 0.0;

    private final Map<String, Van> database = new HashMap<>();
    private final NotificationService notificationService;

    public VanLogistics(NotificationService notificationService) {
        if (notificationService == null) {
            throw new IllegalArgumentException("Сервис уведомлений не может быть null!");
        }
        this.notificationService = notificationService;
    }

    public void registerRental(String email, Van van) throws DuplicateSubscriptionException {
        if (van == null) {
            throw new IllegalArgumentException("Нельзя зарегистрировать пустой заказ аренды (null)!");
        }
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new InvalidEmailException(
                    "Некорректный формат Email: \"" + email + "\"! Ожидается формат user@domain.zone");
        }
        if (database.containsKey(email)) {
            throw new DuplicateSubscriptionException(
                    "Пользователь с email " + email + " уже зарегистрирован в системе каршеринга!");
        }
        database.put(email, van);
        log.debug("Зарегистрирован заказ аренды для {}", email);
    }

    public Van findVanByEmail(String email) throws SubscriptionNotFoundException {
        Van van = database.get(email);
        if (van == null) {
            throw new SubscriptionNotFoundException(
                    "Пользователь с email " + email + " не зарегистрирован в системе каршеринга!");
        }
        return van;
    }

    public void processPaymentByEmail(String email)
            throws SubscriptionNotFoundException, PromoCodeExpiredException, InsufficientFundsException {
        Van van = findVanByEmail(email);

        double finalPrice = van.calculateBillingPrice();
        double availableFunds = van.getAvailableFunds();

        if (availableFunds < finalPrice) {
            throw new InsufficientFundsException(String.format(Locale.ROOT,
                    "Недостаточно средств для оплаты аренды клиента %s! Требуется: %.2f руб., доступно: %.2f руб.",
                    van.getOwnerName(), finalPrice, availableFunds));
        }

        van.writeOff(finalPrice);
        totalRevenue += finalPrice;
        totalPaymentsCount++;
        log.info("Проведена оплата аренды для {} на сумму {} руб.", email, finalPrice);

        String message = String.format(Locale.ROOT,
                "Уважаемый %s, оплата аренды фургона %s (%s) прошла успешно. Итоговая сумма: %.2f руб.",
                van.getOwnerName(), van.getModel(), van.getSize(), finalPrice);
        notificationService.sendNotification(message, email);
    }

    /**
     * Возвращает список VIP-клиентов, чья итоговая стоимость аренды строго больше minPrice.
     */
    public List<Van> findVipClients(double minPrice) {
        return database.values().stream()
                .filter(van -> safeCalculatePrice(van) > minPrice)
                .toList();
    }

    /**
     * Рассчитывает суммарную стоимость всех заказов, зарегистрированных в базе (прогнозируемая выручка).
     */
    public double calculateTotalRevenue() {
        return database.values().stream()
                .mapToDouble(this::safeCalculatePrice)
                .sum();
    }

    /**
     * Подсчитывает количество заказов указанного размера фургона (например, Van.SIZE_LARGE).
     */
    public long countBySize(String size) {
        return database.values().stream()
                .filter(van -> van.getSize().equals(size))
                .count();
    }

    /**
     * Группирует клиентов по размерам фургонов и подсчитывает количество заказов в каждой группе.
     */
    public Map<String, Long> groupBySize() {
        return database.values().stream()
                .collect(Collectors.groupingBy(Van::getSize, Collectors.counting()));
    }

    public List<Van> findAllRentals() {
        return database.values().stream().toList();
    }

    private double safeCalculatePrice(Van van) {
        try {
            return van.calculateBillingPrice();
        } catch (PromoCodeExpiredException e) {
            log.warn("Расчет цены для {} ({}) пропущен: {}", van.getOwnerName(), van.getModel(), e.getMessage());
            return 0.0;
        }
    }

    public int getDatabaseSize() {
        return database.size();
    }

    public static int getTotalPaymentsCount() {
        return totalPaymentsCount;
    }

    public static double getTotalRevenue() {
        return totalRevenue;
    }

    public static void printGlobalStats() {
        System.out.println("\n--- ГЛОБАЛЬНАЯ СТАТИСТИКА КАРШЕРИНГА ---");
        System.out.println("Всего успешных оплат аренды: " + totalPaymentsCount);
        System.out.printf(Locale.ROOT, "Общая выручка компании: %.2f руб.%n", totalRevenue);
        System.out.println("----------------------------------------");
    }
}
