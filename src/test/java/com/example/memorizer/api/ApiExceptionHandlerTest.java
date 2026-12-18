package com.example.memorizer.api;

import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяет единый формат ошибок REST API. Тестовый контроллер лежит в пакете api,
 * так как обработчик применяется только к контроллерам этого пакета.
 */
class ApiExceptionHandlerTest {

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @RestController
    static class ThrowingController {

        record Body(@NotBlank(message = "Введите название") String title) {
        }

        @GetMapping("/test/not-found")
        void notFound() {
            throw new ResourceNotFoundException("Колода не найдена");
        }

        @GetMapping("/test/denied")
        void denied() {
            throw new AccessDeniedException("internal details must not leak");
        }

        @GetMapping("/test/field")
        void field() {
            throw new FormFieldException("email", "Эта почта уже используется");
        }

        @GetMapping("/test/rule")
        void rule() {
            throw new BusinessRuleException("Нельзя заблокировать самого себя");
        }

        @PostMapping("/test/validated")
        void validated(@Valid @RequestBody Body body) {
        }
    }

    @Test
    void resourceNotFound_returns404WithMessage() throws Exception {
        mvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Колода не найдена"))
                .andExpect(jsonPath("$.field").doesNotExist());
    }

    @Test
    void accessDenied_returns403WithoutInternalDetails() throws Exception {
        mvc.perform(get("/test/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Недостаточно прав для этого действия"));
    }

    @Test
    void formFieldException_returns400WithFieldName() throws Exception {
        mvc.perform(get("/test/field"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Эта почта уже используется"))
                .andExpect(jsonPath("$.field").value("email"));
    }

    @Test
    void businessRuleException_returns400WithMessage() throws Exception {
        mvc.perform(get("/test/rule"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Нельзя заблокировать самого себя"));
    }

    @Test
    void beanValidationFailure_returns400WithFieldAndMessage() throws Exception {
        mvc.perform(post("/test/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.field").value("title"))
                .andExpect(jsonPath("$.message").value("Введите название"));
    }

    @Test
    void malformedJson_returns400WithGenericMessage() throws Exception {
        mvc.perform(post("/test/validated")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Некорректный формат запроса"));
    }
}
