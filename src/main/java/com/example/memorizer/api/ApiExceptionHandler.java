package com.example.memorizer.api;

import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Единый формат ошибок REST API: {"message": "...", "field": "..."}.
 * Поле field присутствует только для ошибок конкретного поля формы.
 */
@RestControllerAdvice(basePackages = "com.example.memorizer.api")
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(ResourceNotFoundException e) {
        return body(HttpStatus.NOT_FOUND, null, e.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> forbidden(AccessDeniedException e) {
        return body(HttpStatus.FORBIDDEN, null, "Недостаточно прав для этого действия");
    }

    @ExceptionHandler(FormFieldException.class)
    public ResponseEntity<Map<String, String>> formField(FormFieldException e) {
        return body(HttpStatus.BAD_REQUEST, e.getField(), e.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, String>> businessRule(BusinessRuleException e) {
        return body(HttpStatus.BAD_REQUEST, null, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validation(MethodArgumentNotValidException e) {
        var error = e.getBindingResult().getFieldErrors().stream().findFirst();
        String field = error.map(f -> f.getField()).orElse(null);
        String message = error.map(f -> f.getDefaultMessage()).orElse("Некорректные данные");
        return body(HttpStatus.BAD_REQUEST, field, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException e) {
        return body(HttpStatus.BAD_REQUEST, null, "Некорректный формат запроса");
    }

    private ResponseEntity<Map<String, String>> body(HttpStatus status, String field, String message) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("message", message);
        if (field != null) {
            map.put("field", field);
        }
        return ResponseEntity.status(status).body(map);
    }
}
