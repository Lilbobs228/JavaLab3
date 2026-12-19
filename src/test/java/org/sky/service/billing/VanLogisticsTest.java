package org.sky.service.billing;

import net.datafaker.Faker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.sky.service.exception.DuplicateSubscriptionException;
import org.sky.service.exception.InsufficientFundsException;
import org.sky.service.exception.SubscriptionNotFoundException;
import org.sky.service.model.UserVan;
import org.sky.service.model.Van;
import org.sky.service.service.impl.EmailNotification;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VanLogisticsTest {

    @Test
    void shouldThrowSubscriptionNotFoundExceptionForUnknownEmail() {
        // Arrange
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        String unknownEmail = "fake@mail.com";

        // Act
        Executable action = () -> logistics.processPaymentByEmail(unknownEmail);

        // Assert
        assertThrows(SubscriptionNotFoundException.class, action);
    }

    @Test
    void shouldFindOnlyVipClientsAboveThreshold() throws Exception {
        // Arrange
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        logistics.registerRental("cheap@mail.ru", new UserVan("Дешевый", "Porter", 2000.0, Van.SIZE_SMALL, 10000.0));
        logistics.registerRental("mid@mail.ru", new UserVan("Средний", "Sprinter", 6000.0, Van.SIZE_SMALL, 10000.0));
        logistics.registerRental("vip1@mail.ru", new UserVan("VIP Один", "Sprinter", 12000.0, Van.SIZE_SMALL, 20000.0));
        logistics.registerRental("vip2@mail.ru", new UserVan("VIP Два", "Volvo", 20000.0, Van.SIZE_SMALL, 30000.0));

        // Act
        List<Van> vipClients = logistics.findVipClients(5000.0);

        // Assert
        assertEquals(3, vipClients.size());
        assertTrue(vipClients.stream().allMatch(van -> van.getBasePrice() > 5000.0));
    }

    @Test
    void shouldCalculateTotalRevenueViaStreamApi() throws Exception {
        // Arrange
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        logistics.registerRental("a@mail.ru", new UserVan("Клиент A", "Porter", 2000.0, Van.SIZE_SMALL, 5000.0));
        logistics.registerRental("b@mail.ru", new UserVan("Клиент B", "Sprinter", 3000.0, Van.SIZE_MEDIUM, 5000.0));
        logistics.registerRental("c@mail.ru", new UserVan("Клиент C", "Volvo", 5000.0, Van.SIZE_LARGE, 10000.0));

        // Act
        double totalRevenue = logistics.calculateTotalRevenue();

        // Assert: 2000 * 1.0 + 3000 * 1.35 + 5000 * 1.80 = 15050.00
        assertEquals(15050.00, totalRevenue, 0.001);
    }

    @Test
    void shouldCountAndGroupRentalsBySize() throws Exception {
        // Arrange
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        logistics.registerRental("s1@mail.ru", new UserVan("S1", "Porter", 2000.0, Van.SIZE_SMALL, 5000.0));
        logistics.registerRental("s2@mail.ru", new UserVan("S2", "Porter", 2000.0, Van.SIZE_SMALL, 5000.0));
        logistics.registerRental("m1@mail.ru", new UserVan("M1", "Sprinter", 3000.0, Van.SIZE_MEDIUM, 5000.0));
        logistics.registerRental("l1@mail.ru", new UserVan("L1", "Volvo", 5000.0, Van.SIZE_LARGE, 5000.0));
        logistics.registerRental("l2@mail.ru", new UserVan("L2", "Volvo", 5000.0, Van.SIZE_LARGE, 5000.0));

        // Act
        long largeCount = logistics.countBySize(Van.SIZE_LARGE);
        Map<String, Long> grouped = logistics.groupBySize();

        // Assert
        assertEquals(2, largeCount);
        assertEquals(2, grouped.get(Van.SIZE_SMALL));
        assertEquals(1, grouped.get(Van.SIZE_MEDIUM));
        assertEquals(2, grouped.get(Van.SIZE_LARGE));
        assertEquals(5, logistics.getDatabaseSize());
    }

    @Test
    void shouldThrowDuplicateSubscriptionExceptionOnDuplicateEmail() throws Exception {
        // Arrange
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        String email = "ivan@mail.ru";
        logistics.registerRental(email, new UserVan("Иван Иванов", "Sprinter", 3000.0, 5000.0));
        Van duplicate = new UserVan("Другой Иван", "Porter", 2000.0, 5000.0);

        // Act
        Executable action = () -> logistics.registerRental(email, duplicate);

        // Assert
        assertThrows(DuplicateSubscriptionException.class, action);
        assertEquals(1, logistics.getDatabaseSize());
    }

    @Test
    void shouldThrowInsufficientFundsExceptionAndKeepBalance() throws Exception {
        // Arrange
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        UserVan poorVan = new UserVan("Мария Волкова", "Hyundai Porter", 2500.0, Van.SIZE_LARGE, 50.0);
        logistics.registerRental("maria@mail.ru", poorVan);

        // Act
        Executable action = () -> logistics.processPaymentByEmail("maria@mail.ru");

        // Assert
        assertThrows(InsufficientFundsException.class, action);
        assertEquals(50.0, poorVan.getBalance(), 0.001);
    }

    @Test
    void shouldProcessPaymentAndWriteOffBalance() throws Exception {
        // Arrange
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        UserVan van = new UserVan("Иван Иванов", "Mercedes-Benz Sprinter", 3000.0, Van.SIZE_MEDIUM, 10000.0);
        logistics.registerRental("ivan@mail.ru", van);

        // Act
        logistics.processPaymentByEmail("ivan@mail.ru");

        // Assert: 10000 - (3000 * 1.35) = 5950.00
        assertEquals(5950.00, van.getBalance(), 0.001);
    }

    @Test
    void shouldRegisterFiftyUniqueClientsGeneratedByDatafaker() throws Exception {
        // Arrange
        Faker faker = new Faker(Locale.ENGLISH);
        VanLogistics logistics = new VanLogistics(new EmailNotification());
        int targetCount = 50;

        // Act
        for (int i = 0; i < targetCount; i++) {
            String email = faker.internet().emailAddress().replace("@", i + "@");
            Van van = UserVan.builder()
                    .ownerName(faker.name().fullName())
                    .model("Ford Transit")
                    .basePrice(faker.number().randomDouble(2, 1500, 5000))
                    .size(Van.SIZE_SMALL)
                    .balance(10000.0)
                    .build();
            logistics.registerRental(email, van);
        }

        // Assert
        assertEquals(targetCount, logistics.getDatabaseSize());
        assertEquals(targetCount, logistics.findAllRentals().size());
    }
}
