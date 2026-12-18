package com.example.memorizer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalTime;

/** Форма настроек профиля. */
@Getter
@Setter
public class ProfileForm {

    @NotBlank(message = "Введите e-mail")
    @Email(message = "Некорректный адрес e-mail")
    @Size(max = 255, message = "E-mail слишком длинный")
    private String email;

    @NotNull(message = "Укажите число карточек")
    @Min(value = 1, message = "Не меньше 1 карточки в день")
    @Max(value = 200, message = "Не больше 200 карточек в день")
    private Integer dailyNewCards;

    private boolean remindersEnabled;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime reminderTime;
}
