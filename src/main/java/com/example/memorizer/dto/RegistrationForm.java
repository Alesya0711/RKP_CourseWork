package com.example.memorizer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Данные формы регистрации. Проверяются на сервере (и дублируются атрибутами HTML на клиенте). */
@Getter
@Setter
public class RegistrationForm {

    @NotBlank(message = "Введите логин")
    @Size(min = 3, max = 50, message = "Логин должен содержать от 3 до 50 символов")
    private String username;

    @NotBlank(message = "Введите e-mail")
    @Email(message = "Некорректный адрес e-mail")
    @Size(max = 255, message = "E-mail слишком длинный")
    private String email;

    @NotBlank(message = "Введите пароль")
    @Size(min = 6, max = 72, message = "Пароль должен содержать от 6 до 72 символов")
    private String password;

    @NotBlank(message = "Повторите пароль")
    private String confirmPassword;
}
