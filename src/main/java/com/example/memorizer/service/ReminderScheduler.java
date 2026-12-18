package com.example.memorizer.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Планировщик автоматической проверки и отправки напоминаний пользователям.
 * Запускает проверку с заданным интервалом, если автоматическая рассылка
 * включена в настройках приложения.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.reminders.enabled",
        havingValue = "true"
)
public class ReminderScheduler {

    /** Часовой пояс Москвы, используемый для фиксации времени запуска проверки. */
    private static final ZoneId MOSCOW_ZONE =
            ZoneId.of("Europe/Moscow");

    /** Сервис для проверки условий и отправки напоминаний пользователям. */
    private final ReminderService reminderService;

    /**
     * Выполняет периодическую проверку напоминаний и запускает их отправку.
     * Интервал и начальная задержка задаются в настройках приложения.
     * Результат выполнения и возможные ошибки записываются в журнал.
     * Исключения при рассылке перехватываются, чтобы не допустить
     * прерывания работы планировщика.
     */
    @Scheduled(
            fixedDelayString = "${app.reminders.check-interval-ms:300000}",
            initialDelayString = "${app.reminders.initial-delay-ms:60000}"
    )
    public void run() {
        LocalDateTime start = LocalDateTime.now(MOSCOW_ZONE);

        log.info("=== Запуск проверки напоминаний: {} ===", start);

        try {
            int sent = reminderService.sendDueReminders();

            log.info(
                    "Проверка напоминаний завершена. Отправлено писем: {}",
                    sent
            );

        } catch (Exception e) {
            log.error("Ошибка при автоматической рассылке напоминаний", e);
        }
    }
}