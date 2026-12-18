package com.example.memorizer.domain.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Этап изучения карточки, соответствующий полю status
 * сущности прогресса пользователя.
 */
@Schema(description = "Статус изучения учебной карточки")
public enum CardStatus {

    @Schema(description = "Новая карточка, ещё не изучалась")
    NEW,

    @Schema(description = "Карточка находится в процессе изучения")
    LEARNING,

    @Schema(description = "Карточка выучена и доступна для повторения")
    REVIEW
}