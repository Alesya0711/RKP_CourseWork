package com.example.memorizer.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Тип условия получения достижения.
 * Используется в поле condition_type таблицы achievements.
 */
@Schema(description = "Тип условия для получения достижения")
public enum ConditionType {

    @Schema(description = "Количество дней подряд, в течение которых пользователь занимается обучением")
    STREAK,

    @Schema(description = "Количество накопленных очков опыта")
    XP,

    @Schema(description = "Количество карточек, по которым пользователь выполнил повторение")
    CARDS_REVIEWED
}