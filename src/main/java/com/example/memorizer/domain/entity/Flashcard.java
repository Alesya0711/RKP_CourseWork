package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Сущность учебной карточки.
 * Содержит вопрос, ответ и дополнительные параметры,
 * необходимые для организации процесса обучения.
 * Карточка принадлежит определённой колоде и имеет тип.
 * Соответствует таблице flashcards базы данных.
 */
@Entity
@Table(name = "flashcards")
@Getter
@Setter
@NoArgsConstructor
public class Flashcard {

    /**
     * Уникальный идентификатор карточки.
     * Генерируется автоматически при добавлении записи.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "card_id")
    private Long id;

    /**
     * Колода, к которой относится карточка.
     * Связь Many-to-One с сущностью Deck.
     * Данные колоды загружаются по требованию.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_id")
    private Deck deck;

    /**
     * Тип учебной карточки.
     * Связь Many-to-One со справочником CardType.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_type_id")
    private CardType cardType;

    /**
     * Лицевая сторона карточки — вопрос или учебное задание.
     * Обязательное текстовое поле.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    /**
     * Обратная сторона карточки — правильный ответ или объяснение.
     * Обязательное текстовое поле.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;

    /**
     * Эталонный ответ для автоматической проверки введённого текста.
     * Используется для карточек с вводом ответа.
     * Может отсутствовать у карточек других типов.
     */
    @Column(name = "expected_answer", columnDefinition = "TEXT")
    private String expectedAnswer;

    /**
     * Дата и время создания карточки.
     * Автоматически устанавливается Hibernate при добавлении записи
     * и не изменяется впоследствии.
     */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Набор тегов, связанных с карточкой.
     * Реализует связь Many-to-Many с сущностью Tag
     * через промежуточную таблицу card_tags.
     * Коллекция изначально создаётся пустой.
     */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "card_tags",
            joinColumns = @JoinColumn(name = "card_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<Tag> tags = new HashSet<>();
}