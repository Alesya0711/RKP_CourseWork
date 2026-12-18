package com.example.memorizer.api;

import com.example.memorizer.dto.ProfileForm;
import com.example.memorizer.dto.ProfileView;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.service.ProfileService;
import com.example.memorizer.web.CurrentUserResolver;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.Map;

/**
 * REST-контроллер для работы с профилем пользователя.
 * Обеспечивает получение информации о профиле,
 * просмотр и изменение пользовательских настроек.
 */
@Tag(
        name = "Профиль пользователя",
        description = "Просмотр профиля, получение и изменение настроек пользователя"
)
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ApiProfileController {

    private final ProfileService profileService;
    private final CurrentUserResolver currentUser;

    /**
     * Возвращает информацию о профиле текущего пользователя,
     * включая сведения о достижениях.
     *
     * @param authentication данные текущего пользователя
     * @return информация о профиле
     */
    @Operation(
            summary = "Получение профиля",
            description = "Возвращает данные профиля текущего пользователя и информацию о его достижениях."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Профиль успешно получен"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping
    public ProfileView getProfile(Authentication authentication) {
        Long userId = currentUser.id(authentication);
        return profileService.view(userId);
    }

    /**
     * Возвращает текущие настройки профиля пользователя.
     *
     * @param authentication данные текущего пользователя
     * @return настройки профиля
     */
    @Operation(
            summary = "Получение настроек профиля",
            description = "Возвращает текущие настройки пользователя для последующего просмотра или редактирования."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Настройки успешно получены"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping("/settings")
    public ProfileForm getSettings(Authentication authentication) {
        Long userId = currentUser.id(authentication);
        return profileService.getForm(userId);
    }

    /**
     * Обновляет настройки профиля текущего пользователя.
     *
     * @param form новые значения настроек профиля
     * @param authentication данные текущего пользователя
     * @return обновлённая информация о профиле или сообщение об ошибке
     */
    @Operation(
            summary = "Обновление настроек профиля",
            description = "Проверяет и сохраняет новые настройки профиля. "
                    + "При успешном обновлении возвращает актуальные данные профиля."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Настройки успешно обновлены"),
            @ApiResponse(responseCode = "400", description = "Ошибка валидации или некорректное значение поля"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @PutMapping("/settings")
    public ResponseEntity<?> updateSettings(
            @Valid @RequestBody ProfileForm form,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);

        try {
            profileService.update(userId, form);

            // Возвращаем обновлённый профиль.
            return ResponseEntity.ok(profileService.view(userId));

        } catch (FormFieldException e) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "field", e.getField(),
                            "message", e.getMessage()
                    )
            );
        }
    }
}