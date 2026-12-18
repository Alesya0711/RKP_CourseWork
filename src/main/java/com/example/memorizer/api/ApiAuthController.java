
package com.example.memorizer.api;

import com.example.memorizer.domain.entity.User;
import com.example.memorizer.dto.RegistrationForm;
import com.example.memorizer.exception.RegistrationException;
import com.example.memorizer.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Objects;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST-контроллер для регистрации пользователей,
 * авторизации, проверки текущей сессии и выхода из системы.
 */
@Tag(
        name = "Аутентификация",
        description = "Регистрация, вход, проверка текущего пользователя и завершение сессии"
)
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class ApiAuthController {

    private final UserService userService;

    private final AuthenticationManager authenticationManager;

    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    /**
     * Регистрирует нового пользователя.
     *
     * @param request данные для регистрации
     * @return результат регистрации или сообщение об ошибке
     */
    @Operation(
            summary = "Регистрация пользователя",
            description = "Создаёт новую учётную запись по имени пользователя, электронной почте и паролю."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Пользователь успешно зарегистрирован"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные или пароли не совпадают"),
            @ApiResponse(responseCode = "409", description = "Пользователь с такими данными уже существует")
    })
    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody ApiRegisterRequest request) {

        if (!Objects.equals(request.password(), request.confirmPassword())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Пароли не совпадают"));
        }

        RegistrationForm form = new RegistrationForm();
        form.setUsername(request.username());
        form.setEmail(request.email());
        form.setPassword(request.password());

        try {
            User user = userService.register(form);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "message", "Регистрация прошла успешно",
                            "username", user.getUsername(),
                            "userId", user.getId()
                    ));

        } catch (RegistrationException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "message", e.getMessage()
                    ));
        }
    }

    /**
     * Выполняет вход пользователя в систему.
     *
     * @param request данные для авторизации
     * @param httpRequest HTTP-запрос
     * @param httpResponse HTTP-ответ
     * @return результат авторизации
     */
    @Operation(
            summary = "Авторизация пользователя",
            description = "Проверяет логин и пароль, создаёт контекст безопасности и сохраняет его в HTTP-сессии."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Авторизация прошла успешно"),
            @ApiResponse(responseCode = "401", description = "Неверный логин или пароль"),
            @ApiResponse(responseCode = "403", description = "Учётная запись заблокирована")
    })
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody ApiLoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(),
                            request.password()
                    )
            );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            securityContextRepository.saveContext(
                    context,
                    httpRequest,
                    httpResponse
            );

            return ResponseEntity.ok(Map.of(
                    "message", "Авторизация прошла успешно",
                    "username", authentication.getName()
            ));

        } catch (DisabledException e) {
            SecurityContextHolder.clearContext();

            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(
                            "message", "Учётная запись заблокирована"
                    ));

        } catch (AuthenticationException e) {
            SecurityContextHolder.clearContext();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message", "Неверный логин или пароль"
                    ));
        }
    }

    /**
     * Возвращает информацию о текущем авторизованном пользователе.
     *
     * @param authentication данные текущей аутентификации
     * @return имя пользователя и признак административной роли
     */
    @Operation(
            summary = "Проверка текущей сессии",
            description = "Возвращает имя пользователя и признак наличия роли администратора."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Данные текущего пользователя получены"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return Map.of(
                "username", authentication.getName(),
                "admin", admin
        );
    }

    /**
     * Завершает текущую пользовательскую сессию.
     *
     * @param httpRequest HTTP-запрос
     * @return пустой ответ с кодом 200
     */
    @Operation(
            summary = "Выход из системы",
            description = "Завершает HTTP-сессию и очищает контекст безопасности. "
                    + "Если сессия отсутствует, запрос также завершается успешно."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Сессия успешно завершена")
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        var session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok().build();
    }
}
