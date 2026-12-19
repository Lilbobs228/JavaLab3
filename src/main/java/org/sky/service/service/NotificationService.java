package org.sky.service.service;

/**
 * Интерфейс стратегии отправки уведомлений клиентам.
 */
public interface NotificationService {
    void sendNotification(String message, String recipient);
}
