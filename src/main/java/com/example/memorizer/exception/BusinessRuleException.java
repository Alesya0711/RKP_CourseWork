package com.example.memorizer.exception;

/** Нарушение бизнес-правила (например, попытка заблокировать самого себя). Сообщение показывается пользователю. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
