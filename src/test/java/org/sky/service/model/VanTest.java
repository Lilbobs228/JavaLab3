package org.sky.service.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.sky.service.exception.InvalidSubscriptionException;
import org.sky.service.exception.PromoCodeExpiredException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VanTest {

    @Test
    void shouldCalculateUserVanPriceWithSizeLoadersAndPromo() throws PromoCodeExpiredException {
        // Arrange
        LoaderService loader = new LoaderService("Услуги грузчика", 750.0);
        LoaderService packing = new LoaderService("Упаковка и страховка груза", 1000.0);
        PromoCode promo = new PromoCode("WELCOME10", 10.0, LocalDate.now().plusDays(10));

        UserVan van = new UserVan("Иван Иванов", "Mercedes-Benz Sprinter", 3000.0, Van.SIZE_MEDIUM, 10000.0);
        van.addLoader(loader, 2);
        van.addLoader(packing);
        van.addPromo(promo);

        // Act
        double finalPrice = van.calculateBillingPrice();

        // Assert: (3000 * 1.35 + (750 + 1000) * 2) * 0.9 = 6795.00
        assertEquals(6795.00, finalPrice, 0.001);
    }

    @Test
    void shouldCalculateCorporateVanPriceWithLicensesAndDiscount() throws PromoCodeExpiredException {
        // Arrange
        LoaderService packing = new LoaderService("Упаковка и страховка груза", 1000.0);
        PromoCode promo = new PromoCode("BIZ-2027", 5.0, LocalDate.now().plusDays(10));

        CorporateVan van = new CorporateVan(
                "ООО Вектор", "Volvo FH", 5000.0, Van.SIZE_LARGE, 5, 0.15, 35000.0, 10000.0);
        van.addLoader(packing, 4);
        van.addPromo(promo);

        // Act
        double finalPrice = van.calculateBillingPrice();

        // Assert: ((5000 * 1.80 * 5 + 1000 * 4) * 0.85) * 0.95 = 39567.50
        assertEquals(39567.50, finalPrice, 0.001);
    }

    @Test
    void shouldBuildUserVanWithOptionsViaSuperBuilder() throws PromoCodeExpiredException {
        // Arrange
        LoaderService loader = new LoaderService("Услуги грузчика", 750.0);

        // Act
        UserVan van = UserVan.builder()
                .ownerName("Иван Иванов")
                .model("Mercedes-Benz Sprinter")
                .basePrice(3000.0)
                .size(Van.SIZE_MEDIUM)
                .balance(10000.0)
                .loaderHours(2)
                .appliedLoaders(List.of(loader))
                .build();
        double finalPrice = van.calculateBillingPrice();

        // Assert: 3000 * 1.35 + 750 * 2 = 5550.00
        assertEquals("Иван Иванов", van.getOwnerName());
        assertEquals(2, van.getLoaderHours());
        assertEquals(1, van.getAppliedLoaders().size());
        assertEquals(5550.00, finalPrice, 0.001);
    }

    @Test
    void shouldThrowInvalidSubscriptionExceptionOnNegativePrice() {
        // Arrange
        String owner = "Петр Петров";
        double negativePrice = -100.0;

        // Act
        Executable action = () -> new UserVan(owner, "Ford Transit", negativePrice);

        // Assert
        assertThrows(InvalidSubscriptionException.class, action);
    }

    @Test
    void shouldThrowInvalidSubscriptionExceptionOnBlankOwnerName() {
        // Arrange
        String blankOwner = "   ";

        // Act
        Executable action = () -> new UserVan(blankOwner, "Ford Transit", 500.0);

        // Assert
        assertThrows(InvalidSubscriptionException.class, action);
    }

    @Test
    void shouldThrowPromoCodeExpiredExceptionForExpiredPromo() {
        // Arrange
        PromoCode expiredPromo = new PromoCode("OLD2026", 20.0, LocalDate.now().minusDays(1));
        UserVan van = new UserVan("Олег Козлов", "Ford Transit", 2500.0, 5000.0);
        van.addPromo(expiredPromo);

        // Act
        Executable action = van::calculateBillingPrice;

        // Assert
        assertThrows(PromoCodeExpiredException.class, action);
    }
}
