package com.example.memorizer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Форма создания и редактирования карточки. */
@Getter
@Setter
public class CardForm {

    @NotNull(message = "Выберите тип карточки")
    private Long cardTypeId;

    @NotBlank(message = "Введите вопрос")
    private String question;

    @NotBlank(message = "Введите ответ")
    private String answer;

    /** Эталонный ответ для автопроверки (только для карточек с вводом ответа). */
    private String expectedAnswer;

    /** Теги через запятую. */
    private String tags;

    /** Колода (используется только для ссылки «Отмена»). */
    private Long deckId;
}
