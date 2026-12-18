package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Сущность справочника типов учебных карточек.
 * Содержит перечень доступных типов карточек,
 * используемых при создании и редактировании учебных материалов.
 * Соответствует таблице card_types базы данных.
 */
@Entity
@Table(name = "card_types")
@Getter
@Setter
@NoArgsConstructor
public class CardType {

    /**
     * Уникальный идентификатор типа карточки.
     * Генерируется автоматически при добавлении записи.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "card_type_id")
    private Long id;

    /**
     * Название типа карточки.
     * Обязательное поле, значение должно быть уникальным.
     * Максимальная длина — 30 символов.
     */
    @Column(nullable = false, unique = true, length = 30)
    private String name;
}