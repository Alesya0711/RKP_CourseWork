
package com.example.memorizer.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApiRegisterRequest(

        @NotBlank(message = "Введите логин")
        @Size(min = 3, max = 50, message = "Логин должен содержать от 3 до 50 символов")
        String username,

        @NotBlank(message = "Введите e-mail")
        @Email(message = "Некорректный адрес e-mail")
        @Size(max = 255, message = "E-mail слишком длинный")
        String email,

        @NotBlank(message = "Введите пароль")
        @Size(min = 6, max = 72, message = "Пароль должен содержать от 6 до 72 символов")
        String password,

        @NotBlank(message = "Повторите пароль")
        String confirmPassword
) {}
