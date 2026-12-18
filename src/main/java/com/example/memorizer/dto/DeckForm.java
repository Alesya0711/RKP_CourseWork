package com.example.memorizer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Форма создания и редактирования колоды. */
@Getter
@Setter
public class DeckForm {

    @NotBlank(message = "Введите название колоды")
    @Size(max = 100, message = "Название не длиннее 100 символов")
    private String title;

    private String description;

    private boolean publicDeck;

    /** Учитывается только для администратора. */
    private boolean systemDeck;
}
