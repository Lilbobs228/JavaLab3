package org.sky.service.model;

import lombok.Getter;
import lombok.ToString;

/**
 * Дополнительная услуга каршеринга (например, работа грузчика или упаковка груза).
 */
@Getter
@ToString
public class LoaderService {
    private final String name;
    private double hourlyRate;

    public LoaderService(String name, double hourlyRate) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Название услуги не может быть пустым!");
        }
        this.name = name;
        setHourlyRate(hourlyRate);
    }

    public void setHourlyRate(double hourlyRate) {
        if (!Double.isFinite(hourlyRate) || hourlyRate < 0) {
            throw new IllegalArgumentException(
                    "Почасовая ставка должна быть неотрицательным числом! Передано: " + hourlyRate);
        }
        this.hourlyRate = hourlyRate;
    }
}
