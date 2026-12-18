package com.example.memorizer.api;

import com.example.memorizer.dto.StatsFilter;
import com.example.memorizer.dto.StatsReport;
import com.example.memorizer.service.StatsService;
import com.example.memorizer.web.CurrentUserResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springdoc.core.annotations.ParameterObject;

/**
 * REST-контроллер для получения статистики обучения пользователя.
 * Обеспечивает формирование статистических данных
 * с учётом заданных параметров фильтрации.
 */
@Tag(
        name = "Статистика обучения",
        description = "Получение статистики учебной активности пользователя"
)
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class ApiStatsController {

    private final StatsService statsService;
    private final CurrentUserResolver currentUser;

    /**
     * Возвращает статистику обучения текущего пользователя.
     *
     * @param filter параметры фильтрации статистических данных
     * @param authentication данные текущего пользователя
     * @return сформированный статистический отчёт
     */
    @Operation(
            summary = "Получение статистики обучения",
            description = "Формирует статистический отчёт по учебной активности текущего пользователя "
                    + "с учётом заданных параметров фильтрации."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Статистика успешно получена"),
            @ApiResponse(responseCode = "400", description = "Некорректные параметры фильтрации"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping
    public StatsReport getStats(
            @ParameterObject
            @ModelAttribute StatsFilter filter,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        return statsService.build(userId, filter);
    }
}