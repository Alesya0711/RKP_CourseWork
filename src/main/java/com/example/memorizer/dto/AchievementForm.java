package com.example.memorizer.dto;

import com.example.memorizer.domain.enums.ConditionType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import io.swagger.v3.oas.annotations.media.Schema;

/** Форма достижения. */
@Getter
@Setter
@Schema(description = "Данные для создания или изменения достижения")
public class AchievementForm {

    @NotBlank(message = "Введите название")
    @Size(max = 100, message = "Название не длиннее 100 символов")
    @Schema(
            description = "Название достижения",
            example = "Первые шаги",
            maxLength = 100,
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String title;

    @Schema(
            description = "Описание достижения",
            example = "Повторите первые 10 карточек"
    )
    private String description;

    @Size(max = 255, message = "Ссылка не длиннее 255 символов")
    @Schema(
            description = "Ссылка на изображение достижения",
            example = "/images/achievements/first.png",
            maxLength = 255
    )
    private String iconUrl;

    @NotNull(message = "Выберите условие")
    @Schema(
            description = "Условие получения достижения",
            example = "CARDS_REVIEWED",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private ConditionType conditionType;

    @NotNull(message = "Укажите порог")
    @Min(value = 1, message = "Порог не меньше 1")
    @Schema(
            description = "Минимальное значение условия для получения достижения",
            example = "10",
            minimum = "1",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private Integer threshold;
}
