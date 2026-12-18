package com.example.memorizer.dto;

import com.example.memorizer.service.AnswerGrade;
import lombok.Getter;
import lombok.Setter;

/** Запрос на отправку ответа в Android-приложении. */
@Getter
@Setter
public class ApiStudyAnswerRequest {

    private Long cardId;

    private AnswerGrade grade;

    private String input;
}