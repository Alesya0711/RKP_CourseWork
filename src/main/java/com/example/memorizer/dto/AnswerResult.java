package com.example.memorizer.dto;

import com.example.memorizer.service.AnswerGrade;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** Результат обработки ответа пользователя. */
@Getter
@AllArgsConstructor
public class AnswerResult {

    private final boolean correct;
    private final AnswerGrade grade;
    private final String correctAnswer;
    private final String nextIntervalText;
    private final boolean typed;
}
