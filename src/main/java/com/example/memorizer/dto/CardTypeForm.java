package com.example.memorizer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Форма типа карточки. */
@Getter
@Setter
public class CardTypeForm {

    @NotBlank(message = "Введите название типа")
    @Size(max = 30, message = "Название не длиннее 30 символов")
    private String name;
}
