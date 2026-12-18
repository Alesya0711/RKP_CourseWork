package com.example.memorizer.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Роль пользователя системы.
 * Хранится в поле role таблицы users и определяет уровень доступа
 * к функциональным возможностям приложения.
 */
@Schema(description = "Роль пользователя в системе")
public enum Role {

    @Schema(description = "Обычный пользователь с доступом к функциям обучения")
    ROLE_USER,

    @Schema(description = "Администратор с доступом к функциям управления системой")
    ROLE_ADMIN
}