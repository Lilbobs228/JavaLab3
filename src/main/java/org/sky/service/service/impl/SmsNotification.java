package org.sky.service.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.sky.service.service.NotificationService;

import java.util.regex.Pattern;

@Slf4j
public class SmsNotification implements NotificationService {
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?:\\+7|8)\\d{10}");

    @Override
    public void sendNotification(String message, String recipient) {
        if (recipient == null || !PHONE_PATTERN.matcher(recipient).matches()) {
            log.warn("Некорректный номер телефона: {}. SMS не отправлено.", recipient);
            return;
        }
        log.info("[SMS] На номер {} отправлено сообщение: {}", recipient, message);
    }
}
