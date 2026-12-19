package org.sky.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.sky.service.billing.VanLogistics;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InsufficientFundsException;
import org.sky.service.exception.InvalidEmailException;
import org.sky.service.exception.InvalidPromoCodeException;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;
import org.sky.service.exception.SubscriptionNotFoundException;
import org.sky.service.model.CorporateVan;
import org.sky.service.model.LoaderService;
import org.sky.service.model.PromoCode;
import org.sky.service.model.UserVan;
import org.sky.service.model.Van;
import org.sky.service.service.NotificationService;
import org.sky.service.service.impl.EmailNotification;
import org.sky.service.service.impl.SmsNotification;

import net.datafaker.Faker;

public class Main {
    private static final List<String> VAN_MODELS = List.of(
            "Mercedes-Benz Sprinter", "Volvo FH", "GAZelle Next", "Ford Transit",
            "Hyundai Porter", "MAN TGE", "Iveco Daily", "Volkswagen Crafter");

    public static void main(String[] args) {
        System.out.println("=== Запуск системы грузового каршеринга (вариант 8, ЛР №3 часть 2) ===\n");

        NotificationService notificationService = new EmailNotification();
        VanLogistics logistics = new VanLogistics(notificationService);

        List<LoaderService> availableLoaders = List.of(
                new LoaderService("Услуги грузчика", 750.0),
                new LoaderService("Упаковка и страховка груза", 1000.0),
                new LoaderService("Такелажные работы", 1200.0));

        List<PromoCode> availablePromos = List.of(
                new PromoCode("WELCOME10", 10.0, LocalDate.now().plusMonths(1)),
                new PromoCode("BIZ-2027", 5.0, LocalDate.now().plusDays(45)),
                new PromoCode("CARGO15", 15.0, LocalDate.now().plusMonths(2)));

        // Этап 3: генерация 50 уникальных клиентов через Datafaker
        System.out.println("--- Этап 3: Генерация 50 клиентов через Datafaker ---");
        generateRandomRentals(logistics, availableLoaders, availablePromos, 50);
        System.out.println("Всего зарегистрировано в HashMap: " + logistics.getDatabaseSize());
        System.out.println("Примеры первых 5 сгенерированных заказов:");
        logistics.findAllRentals().stream()
                .limit(5)
                .forEach(van -> System.out.printf(Locale.ROOT, "  - %s | %s | %s | баланс: %.2f руб.%n",
                        van.getOwnerName(), van.getModel(), van.getSize(), van.getBalance()));

        // Этап 2: демонстрация @SuperBuilder и успешной оплаты
        System.out.println("\n--- Этап 2: Сборка заказов через @SuperBuilder и успешная оплата ---");
        UserVan userRental = UserVan.builder()
                .ownerName("Иван Иванов")
                .model("Mercedes-Benz Sprinter")
                .basePrice(3000.0)
                .size(Van.SIZE_MEDIUM)
                .balance(10000.0)
                .loaderHours(2)
                .appliedLoaders(new ArrayList<>(List.of(availableLoaders.get(0), availableLoaders.get(1))))
                .appliedPromos(new ArrayList<>(List.of(availablePromos.get(0))))
                .build();

        CorporateVan corporateRental = CorporateVan.builder()
                .ownerName("ООО Вектор")
                .model("Volvo FH")
                .basePrice(5000.0)
                .size(Van.SIZE_LARGE)
                .activeLicensesCount(5)
                .discountRate(0.15)
                .balance(35000.0)
                .creditLimit(10000.0)
                .loaderHours(4)
                .appliedLoaders(new ArrayList<>(List.of(availableLoaders.get(1))))
                .appliedPromos(new ArrayList<>(List.of(availablePromos.get(1))))
                .build();

        try {
            logistics.registerRental("ivan@mail.ru", userRental);
            logistics.registerRental("corporate@vector.com", corporateRental);
            logistics.processPaymentByEmail("ivan@mail.ru");
            logistics.processPaymentByEmail("corporate@vector.com");
            System.out.printf(Locale.ROOT, "Остаток баланса Ивана Иванова: %.2f руб.%n", userRental.getBalance());
            System.out.printf(Locale.ROOT, "Остаток кредитного лимита ООО Вектор: %.2f руб.%n",
                    corporateRental.getCreditLimit());
        } catch (DuplicateSubscriptionException | SubscriptionNotFoundException
                 | PromoCodeExpiredException | InsufficientFundsException e) {
            System.err.println("[ОШИБКА ОПЛАТЫ]: " + e.getMessage());
        }

        // Этап 4: аналитика и фильтрация через Stream API
        System.out.println("\n--- Этап 4: Аналитика Stream API ---");
        double forecastRevenue = logistics.calculateTotalRevenue();
        System.out.printf(Locale.ROOT, "Прогнозируемая выручка по всей базе (calculateTotalRevenue): %.2f руб.%n",
                forecastRevenue);

        long largeVans = logistics.countBySize(Van.SIZE_LARGE);
        System.out.println("Количество заказов «" + Van.SIZE_LARGE + "» (countBySize): " + largeVans);

        Map<String, Long> groupedBySize = logistics.groupBySize();
        System.out.println("Группировка клиентов по размерам (groupBySize): " + groupedBySize);

        double vipThreshold = 10000.0;
        List<Van> vipClients = logistics.findVipClients(vipThreshold);
        System.out.printf(Locale.ROOT, "VIP-клиенты с чеком дороже %.0f руб. (findVipClients): %d%n",
                vipThreshold, vipClients.size());
        vipClients.stream()
                .limit(5)
                .forEach(van -> {
                    try {
                        System.out.printf(Locale.ROOT, "  * %s | %s (%s) | %.2f руб.%n",
                                van.getOwnerName(), van.getModel(), van.getSize(), van.calculateBillingPrice());
                    } catch (PromoCodeExpiredException e) {
                        System.out.println("  * " + van.getOwnerName() + " — промокод истек");
                    }
                });

        // Демонстрация обработки собственных исключений (ЛР №3 часть 1)
        System.out.println("\n--- Демонстрация обработки исключений ---");
        demonstrateExceptions(logistics, availablePromos, userRental);

        // Дополнительно: SMS-уведомления с логированием через @Slf4j
        System.out.println("\n--- SMS-уведомления клиентов (@Slf4j) ---");
        NotificationService smsService = new SmsNotification();
        smsService.sendNotification("Ваш фургон Mercedes-Benz Sprinter готов к выдаче.", "+79991234567");
        smsService.sendNotification("Ваш фургон готов к выдаче.", "12345");

        VanLogistics.printGlobalStats();
        System.out.println("\n=== Демонстрация успешно завершена! Система стабильна. ===");
    }

    private static void generateRandomRentals(VanLogistics logistics, List<LoaderService> loaders,
                                              List<PromoCode> promos, int count) {
        Faker faker = new Faker(Locale.ENGLISH);
        Set<String> usedEmails = new HashSet<>();

        int generated = 0;
        while (generated < count) {
            String email = faker.internet().emailAddress();
            if (!usedEmails.add(email)) {
                continue;
            }

            List<LoaderService> randomLoaders = loaders.stream()
                    .filter(loader -> faker.bool().bool())
                    .toList();
            List<PromoCode> randomPromos = promos.stream()
                    .filter(promo -> faker.bool().bool())
                    .toList();
            String model = VAN_MODELS.get(faker.number().numberBetween(0, VAN_MODELS.size()));
            String size = faker.selection().oneOf(Van.SIZE_SMALL, Van.SIZE_MEDIUM, Van.SIZE_LARGE);
            double basePrice = faker.number().randomDouble(2, 1500, 6000);
            double balance = faker.number().randomDouble(2, 3000, 60000);
            int hours = faker.number().numberBetween(1, 7);

            Van van;
            if (faker.number().numberBetween(0, 4) == 0) {
                van = CorporateVan.builder()
                        .ownerName(faker.company().name())
                        .model(model)
                        .basePrice(basePrice)
                        .size(size)
                        .activeLicensesCount(faker.number().numberBetween(1, 11))
                        .discountRate(faker.selection().oneOf(0.0, 0.05, 0.10, 0.15))
                        .balance(balance)
                        .creditLimit(faker.number().randomDouble(2, 0, 20000))
                        .loaderHours(hours)
                        .appliedLoaders(new ArrayList<>(randomLoaders))
                        .appliedPromos(new ArrayList<>(randomPromos))
                        .build();
            } else {
                van = UserVan.builder()
                        .ownerName(faker.name().fullName())
                        .model(model)
                        .basePrice(basePrice)
                        .size(size)
                        .balance(balance)
                        .loaderHours(hours)
                        .appliedLoaders(new ArrayList<>(randomLoaders))
                        .appliedPromos(new ArrayList<>(randomPromos))
                        .build();
            }

            try {
                logistics.registerRental(email, van);
                generated++;
            } catch (DuplicateSubscriptionException e) {
                usedEmails.remove(email);
            }
        }
    }

    private static void demonstrateExceptions(VanLogistics logistics, List<PromoCode> promos, Van existingRental) {
        System.out.println("\n1. Оплата несуществующего Email (SubscriptionNotFoundException):");
        try {
            logistics.processPaymentByEmail("fake@mail.com");
        } catch (SubscriptionNotFoundException e) {
            System.err.println("[ПЕРЕХВАЧЕНО SubscriptionNotFoundException]: " + e.getMessage());
        } catch (PromoCodeExpiredException | InsufficientFundsException e) {
            System.err.println("[НЕОЖИДАННАЯ ОШИБКА]: " + e.getMessage());
        }

        System.out.println("\n2. Создание заказа с отрицательной ценой и пустым именем (InvalidSubscriptionException):");
        try {
            new UserVan("Петр Петров", "Ford Transit", -100.0);
        } catch (InvalidSubscriptionException e) {
            System.err.println("[ПЕРЕХВАЧЕНО InvalidSubscriptionException]: " + e.getMessage());
        }
        try {
            new UserVan("   ", "Ford Transit", 500.0);
        } catch (InvalidSubscriptionException e) {
            System.err.println("[ПЕРЕХВАЧЕНО InvalidSubscriptionException]: " + e.getMessage());
        }

        System.out.println("\n3. Повторная регистрация Email (DuplicateSubscriptionException):");
        try {
            logistics.registerRental("ivan@mail.ru", existingRental);
        } catch (DuplicateSubscriptionException e) {
            System.err.println("[ПЕРЕХВАЧЕНО DuplicateSubscriptionException]: " + e.getMessage());
        }

        System.out.println("\n4. Регистрация с некорректным Email (InvalidEmailException):");
        try {
            logistics.registerRental("not-an-email", new UserVan("Тест Тестов", "Hyundai Porter", 2500.0, 500.0));
        } catch (InvalidEmailException e) {
            System.err.println("[ПЕРЕХВАЧЕНО InvalidEmailException]: " + e.getMessage());
        } catch (DuplicateSubscriptionException e) {
            System.err.println("[НЕОЖИДАННАЯ ОШИБКА]: " + e.getMessage());
        }

        System.out.println("\n5. Некорректные промокоды (InvalidPromoCodeException):");
        try {
            new PromoCode("SALE 2027", 15.0, LocalDate.now().plusDays(10));
        } catch (InvalidPromoCodeException e) {
            System.err.println("[ПЕРЕХВАЧЕНО InvalidPromoCodeException]: " + e.getMessage());
        }
        try {
            new PromoCode("MEGA150", 150.0, LocalDate.now().plusDays(10));
        } catch (InvalidPromoCodeException e) {
            System.err.println("[ПЕРЕХВАЧЕНО InvalidPromoCodeException]: " + e.getMessage());
        }

        System.out.println("\n6. Оплата с истекшим промокодом (PromoCodeExpiredException + finally):");
        try {
            PromoCode expiredPromo = new PromoCode("OLD2026", 20.0, LocalDate.now().minusDays(1));
            Van expiredRental = new UserVan("Олег Козлов", "Ford Transit", 2500.0, 5000.0);
            expiredRental.addPromo(expiredPromo);
            logistics.registerRental("oleg@mail.ru", expiredRental);
            logistics.processPaymentByEmail("oleg@mail.ru");
        } catch (PromoCodeExpiredException e) {
            System.err.println("[ПЕРЕХВАЧЕНО PromoCodeExpiredException]: " + e.getMessage());
        } catch (SubscriptionNotFoundException | InsufficientFundsException | DuplicateSubscriptionException e) {
            System.err.println("[НЕОЖИДАННАЯ ОШИБКА]: " + e.getMessage());
        } finally {
            System.out.println("[FINALLY] Проверка платежа завершена. Списание по просроченному промокоду не произошло.");
        }

        System.out.println("\n7. Недостаточно средств на балансе (InsufficientFundsException):");
        try {
            Van poorRental = new UserVan("Мария Волкова", "Hyundai Porter", 2500.0, Van.SIZE_LARGE, 50.0);
            logistics.registerRental("maria@mail.ru", poorRental);
            logistics.processPaymentByEmail("maria@mail.ru");
        } catch (InsufficientFundsException e) {
            System.err.println("[ПЕРЕХВАЧЕНО InsufficientFundsException]: " + e.getMessage());
        } catch (SubscriptionNotFoundException | PromoCodeExpiredException | DuplicateSubscriptionException e) {
            System.err.println("[НЕОЖИДАННАЯ ОШИБКА]: " + e.getMessage());
        }

        System.out.println("\n8. Передача null в коллекции (IllegalArgumentException):");
        try {
            existingRental.addPromo(null);
        } catch (IllegalArgumentException e) {
            System.err.println("[ПЕРЕХВАЧЕНО IllegalArgumentException]: " + e.getMessage());
        }
        try {
            existingRental.addLoader(null);
        } catch (IllegalArgumentException e) {
            System.err.println("[ПЕРЕХВАЧЕНО IllegalArgumentException]: " + e.getMessage());
        }
    }
}
