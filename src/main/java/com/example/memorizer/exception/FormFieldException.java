package com.example.memorizer.exception;

/** Ошибка проверки данных формы, привязанная к конкретному полю. */
public class FormFieldException extends RuntimeException {

    private final String field;

    public FormFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
