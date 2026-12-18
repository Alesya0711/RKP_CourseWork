package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * Сущность учебной колоды — тематического набора карточек.
 * Содержит информацию о владельце, названии, описании
 * и параметрах доступности колоды.
 * Соответствует таблице decks базы данных.
 */
@Entity
@Table(name = "decks")
@Getter
@Setter
@NoArgsConstructor
public class Deck {

    /**
     * Уникальный идентификатор колоды.
     * Генерируется автоматически при добавлении записи.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "deck_id")
    private Long id;

    /**
     * Пользователь, являющийся владельцем колоды.
     * Связь Many-to-One с сущностью User.
     * Данные владельца загружаются по требованию.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User owner;

    /**
     * Название учебной колоды.
     * Обязательное поле, максимальная длина — 100 символов.
     */
    @Column(nullable = false, length = 100)
    private String title;

    /**
     * Текстовое описание содержания учебной колоды.
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * Признак публичной колоды.
     * Если значение true, колода доступна другим пользователям.
     */
    @Column(name = "is_public", nullable = false)
    private boolean publicDeck;

    /**
     * Признак системной колоды.
     * Отмечает готовую колоду, созданную и опубликованную администратором.
     */
    @Column(name = "is_system", nullable = false)
    private boolean systemDeck;

    /**
     * Дата и время создания колоды.
     * Значение автоматически устанавливается Hibernate
     * при добавлении новой записи и не изменяется впоследствии.
     */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}