package com.example.memorizer.api;

import com.example.memorizer.domain.enums.ConditionType;
import com.example.memorizer.dto.AchievementAdminView;
import com.example.memorizer.dto.AchievementForm;
import com.example.memorizer.service.AchievementAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;

import java.util.Arrays;
import java.util.List;

@Tag(
        name = "Управление достижениями",
        description = "REST API для просмотра, создания, изменения и удаления достижений. Доступно администраторам."
)
@RestController
@RequestMapping("/api/admin/achievements")
@RequiredArgsConstructor
public class ApiAdminAchievementController {

    private final AchievementAdminService service;

    /** Условие получения достижения: значение для отправки на сервер и подпись для экрана. */
    public record ConditionOption(String value, String label) {
    }

    @Operation(
            summary = "Получить список достижений",
            description = "Возвращает список всех достижений с административной информацией."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Список достижений успешно получен"
    )
    @GetMapping
    public List<AchievementAdminView> list() {
        return service.list();
    }

    @Operation(
            summary = "Получить доступные условия достижений",
            description = "Возвращает список условий, которые можно использовать при создании достижения."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Список условий успешно получен"
    )
    @GetMapping("/conditions")
    public List<ConditionOption> conditions() {
        return Arrays.stream(ConditionType.values())
                .map(type -> new ConditionOption(type.name(), label(type)))
                .toList();
    }

    @Operation(
            summary = "Создать достижение",
            description = "Создаёт новое достижение на основе переданных данных."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Достижение успешно создано"),
            @ApiResponse(responseCode = "400", description = "Ошибка проверки входных данных"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @PostMapping
    public ResponseEntity<Void> create(@Valid @RequestBody AchievementForm form) {
        service.create(form);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Operation(
            summary = "Изменить достижение",
            description = "Обновляет данные существующего достижения."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Достижение успешно обновлено"),
            @ApiResponse(responseCode = "400", description = "Ошибка проверки входных данных"),
            @ApiResponse(responseCode = "404", description = "Достижение не найдено"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable Long id, @Valid @RequestBody AchievementForm form) {
        service.update(id, form);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Удалить достижение",
            description = "Удаляет достижение по его идентификатору."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Достижение успешно удалено"),
            @ApiResponse(responseCode = "404", description = "Достижение не найдено"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static String label(ConditionType type) {
        return switch (type) {
            case STREAK -> "Серия дней подряд";
            case XP -> "Очки опыта (XP)";
            case CARDS_REVIEWED -> "Число повторённых карточек";
        };
    }
}
