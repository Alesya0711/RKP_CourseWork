package com.example.memorizer.api;

import com.example.memorizer.service.ReminderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(
        name = "Управление напоминаниями",
        description = "REST API для просмотра состояния службы и ручного запуска рассылки напоминаний. Доступно администраторам."
)
@RestController
@RequestMapping("/api/admin/reminders")
public class ApiAdminReminderController {

    private final ReminderService reminderService;
    private final Clock clock;
    private final boolean enabled;
    private final long intervalMs;

    public ApiAdminReminderController(ReminderService reminderService, Clock clock,
                                      @Value("${app.reminders.enabled:false}") boolean enabled,
                                      @Value("${app.reminders.check-interval-ms:300000}") long intervalMs) {
        this.reminderService = reminderService;
        this.clock = clock;
        this.enabled = enabled;
        this.intervalMs = intervalMs;
    }

    /**
     * Состояние службы автоматической рассылки напоминаний.
     *
     * @param enabled включена ли автоматическая рассылка
     * @param intervalMinutes интервал проверки в минутах
     * @param nowUtc текущее время сервера в UTC
     */
    @Schema(description = "Информация о состоянии службы напоминаний")
    public record Status(

            @Schema(description = "Признак включения автоматической рассылки", example = "true")
            boolean enabled,

            @Schema(description = "Интервал проверки в минутах", example = "5")
            long intervalMinutes,

            @Schema(description = "Текущее время сервера в UTC", example = "14:30")
            String nowUtc
    ) {
    }

    /**
     * Получает текущее состояние службы автоматической рассылки.
     *
     * @return состояние службы, интервал проверки и время UTC
     */
    @Operation(
            summary = "Получить состояние службы напоминаний",
            description = "Возвращает информацию о включении автоматической рассылки, интервале проверки и текущем времени сервера в UTC."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Состояние службы успешно получено"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @GetMapping
    public Status status() {
        LocalTime now = LocalTime.ofInstant(clock.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.MINUTES);
        return new Status(enabled, Math.max(1, intervalMs / 60000), now.toString());
    }

    /**
     * Выполняет ручной запуск проверки напоминаний.
     *
     * @return количество успешно отправленных напоминаний
     */
    @Operation(
            summary = "Запустить рассылку напоминаний",
            description = "Вручную запускает проверку пользователей, которым необходимо отправить напоминание, и возвращает количество отправленных уведомлений."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Проверка выполнена успешно"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @PostMapping("/run")
    public Map<String, Integer> run() {
        return Map.of("sent", reminderService.sendDueReminders());
    }
}
