package com.example.memorizer.api;

import com.example.memorizer.dto.ActivityRow;
import com.example.memorizer.dto.StatsFilter;
import com.example.memorizer.service.AdminReportService;
import com.example.memorizer.service.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

import java.time.LocalDate;
import java.util.List;

@Tag(
        name = "Отчёты и статистика",
        description = "REST API для получения отчётов об активности пользователей за выбранный период. Доступно администраторам."
)
@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class ApiAdminReportController {

    private final StatsService statsService;
    private final AdminReportService adminReportService;

    /**
     * Отчёт об активности пользователей за выбранный период.
     *
     * @param from начало отчётного периода
     * @param to окончание отчётного периода
     * @param rows список записей об активности пользователей
     */
    @Schema(description = "Отчёт об активности пользователей")
    public record ActivityReport(

            @Schema(description = "Начало отчётного периода", example = "2026-12-01")
            LocalDate from,

            @Schema(description = "Окончание отчётного периода", example = "2026-12-10")
            LocalDate to,

            @Schema(description = "Список записей об активности пользователей")
            List<ActivityRow> rows
    ) {
    }

    /**
     * Формирует отчёт об активности пользователей.
     *
     * @param filter параметры фильтрации отчёта
     * @return отчёт с периодом и списком записей об активности
     */
    @Operation(
            summary = "Получить отчёт об активности пользователей",
            description = "Формирует отчёт об активности пользователей за указанный период. Если параметры периода не заданы, используются значения, установленные сервисом статистики."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Отчёт успешно сформирован"),
            @ApiResponse(responseCode = "400", description = "Некорректные параметры периода"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @GetMapping
    public ActivityReport report(
            @ParameterObject @ModelAttribute StatsFilter filter) {

        StatsFilter normalized = statsService.normalize(filter);

        List<ActivityRow> rows = adminReportService.activity(
                normalized.getFrom(),
                normalized.getTo()
        );

        return new ActivityReport(
                normalized.getFrom(),
                normalized.getTo(),
                rows
        );
    }
}
