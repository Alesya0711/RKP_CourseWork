package com.example.memorizer.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import com.example.memorizer.domain.enums.ConditionType;
import io.swagger.v3.oas.annotations.media.Schema;


/**
 * Представление достижения в административном справочнике.
 */
@Getter
@AllArgsConstructor
@Schema(description = "Информация о достижении в административном справочнике")
public class AchievementAdminView {

    @Schema(description = "Идентификатор достижения", example = "1")
    private final Long id;

    @Schema(description = "Название достижения", example = "Первые шаги")
    private final String title;

    @Schema(description = "Описание достижения")
    private final String description;

    @Schema(description = "Ссылка на изображение достижения")
    private final String iconUrl;

    @Schema(description = "Условие получения достижения", example = "CARDS_REVIEWED")
    private final ConditionType conditionType;

    @Schema(description = "Порог получения достижения", example = "10")
    private final int threshold;

    @Schema(description = "Количество пользователей, получивших достижение", example = "25")
    private final long earnedCount;
}
