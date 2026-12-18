package com.example.memorizer.api;

import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.dto.AdminUserView;
import com.example.memorizer.service.AdminUserService;
import com.example.memorizer.service.UserService;
import com.example.memorizer.web.CurrentUserResolver;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(
        name = "Управление пользователями",
        description = "REST API для просмотра пользователей, блокировки учётных записей, изменения ролей и сброса паролей. Доступно администраторам."
)
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class ApiAdminUserController {

    private final AdminUserService adminUserService;
    private final UserService userService;
    private final CurrentUserResolver currentUser;

    /**
     * Запрос на изменение роли пользователя.
     *
     * @param role новая роль пользователя
     */
    @Schema(description = "Данные для изменения роли пользователя")
    public record RoleRequest(

            @NotNull(message = "Выберите роль")
            @Schema(
                    description = "Новая роль пользователя",
                    example = "ROLE_USER",
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            Role role
    ) {
    }

    /**
     * Запрос на установку нового пароля пользователя.
     *
     * @param newPassword новый пароль
     */
    @Schema(description = "Данные для сброса пароля пользователя")
    public record PasswordRequest(

            @NotBlank(message = "Введите новый пароль")
            @Size(min = 6, max = 72, message = "Пароль должен содержать от 6 до 72 символов")
            @Schema(
                    description = "Новый пароль пользователя (от 6 до 72 символов)",
                    example = "NewPass123",
                    minLength = 6,
                    maxLength = 72,
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            String newPassword
    ) {
    }

    @Operation(
            summary = "Получить список пользователей",
            description = "Возвращает список зарегистрированных пользователей с административной информацией."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список пользователей успешно получен"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав")
    })
    @GetMapping
    public List<AdminUserView> users() {
        return adminUserService.users();
    }

    @Operation(
            summary = "Заблокировать пользователя",
            description = "Деактивирует учётную запись пользователя, запрещая ему пользоваться системой."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Пользователь заблокирован"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    @PostMapping("/{id}/block")
    public ResponseEntity<Void> block(@PathVariable Long id, Authentication authentication) {
        adminUserService.setActive(id, false, currentUser.id(authentication));
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Разблокировать пользователя",
            description = "Повторно активирует учётную запись пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Пользователь разблокирован"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    @PostMapping("/{id}/unblock")
    public ResponseEntity<Void> unblock(@PathVariable Long id, Authentication authentication) {
        adminUserService.setActive(id, true, currentUser.id(authentication));
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Изменить роль пользователя",
            description = "Изменяет роль выбранного пользователя в системе."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Роль успешно изменена"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    @PostMapping("/{id}/role")
    public ResponseEntity<Void> changeRole(
            @PathVariable Long id,
            @Valid @RequestBody RoleRequest request,
            Authentication authentication
    ) {
        adminUserService.changeRole(id, request.role(), currentUser.id(authentication));
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Сбросить пароль пользователя",
            description = "Устанавливает новый пароль для выбранной учётной записи."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Пароль успешно изменён"),
            @ApiResponse(responseCode = "400", description = "Пароль не прошёл проверку"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав"),
            @ApiResponse(responseCode = "404", description = "Пользователь не найден")
    })
    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody PasswordRequest request
    ) {
        userService.resetPassword(id, request.newPassword());
        return ResponseEntity.noContent().build();
    }
}
