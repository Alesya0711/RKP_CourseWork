package com.example.memorizer.api;

import com.example.memorizer.dto.CardTypeForm;
import com.example.memorizer.dto.CardTypeView;
import com.example.memorizer.service.CardTypeAdminService;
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
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

@Tag(
        name = "Управление типами карточек",
        description = "REST API для просмотра, создания, изменения и удаления типов карточек. Доступно администраторам."
)
@RestController
@RequestMapping("/api/admin/card-types")
@RequiredArgsConstructor
public class ApiAdminCardTypeController {

    private final CardTypeAdminService service;

    @Operation(
            summary = "Получить список типов карточек",
            description = "Возвращает список всех типов карточек, зарегистрированных в системе."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Список типов карточек успешно получен"
    )
    @GetMapping
    public List<CardTypeView> list() {
        return service.list();
    }

    @Operation(
            summary = "Создать тип карточки",
            description = "Добавляет новый тип карточки в справочник."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Тип карточки успешно создан"),
            @ApiResponse(responseCode = "400", description = "Ошибка проверки входных данных"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @PostMapping
    public ResponseEntity<Void> create(@Valid @RequestBody CardTypeForm form) {
        service.create(form);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Operation(
            summary = "Изменить тип карточки",
            description = "Изменяет название и другие данные существующего типа карточки."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Тип карточки успешно изменён"),
            @ApiResponse(responseCode = "400", description = "Ошибка проверки входных данных"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @PutMapping("/{id}")
    public ResponseEntity<Void> rename(@PathVariable Long id, @Valid @RequestBody CardTypeForm form) {
        service.rename(id, form);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Удалить тип карточки",
            description = "Удаляет тип карточки из справочника по его идентификатору."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Тип карточки успешно удалён"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
