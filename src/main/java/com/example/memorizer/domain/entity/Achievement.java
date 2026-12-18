package com.example.memorizer.domain.entity;

import com.example.memorizer.domain.enums.ConditionType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Сущность достижения пользователя.
 * Содержит информацию о достижении и условии,
 * при выполнении которого пользователь его получает.
 * Соответствует таблице achievements базы данных.
 */
@Entity
@Table(name = "achievements")
@Getter
@Setter
@NoArgsConstructor
public class Achievement {

    /**
     * Уникальный идентификатор достижения.
     * Генерируется автоматически при добавлении записи.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "achievement_id")
    private Long id;

    /**
     * Название достижения.
     * Максимальная длина — 100 символов.
     */
    @Column(nullable = false, length = 100)
    private String title;

    /**
     * Текстовое описание достижения.
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * URL изображения или значка достижения.
     */
    @Column(name = "icon_url")
    private String iconUrl;

    /**
     * Тип условия получения достижения.
     * Определяет, какое достижение необходимо выполнить:
     * серию дней, количество опыта или число повторённых карточек.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "condition_type", nullable = false, length = 20)
    private ConditionType conditionType;

    /**
     * Пороговое значение условия получения достижения.
     * Например, 7 дней непрерывного обучения или 100 очков опыта.
     */
    @Column(nullable = false)
    private int threshold;
}