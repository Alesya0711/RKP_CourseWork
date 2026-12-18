package com.example.memorizer.domain.entity;

import com.example.memorizer.domain.enums.CardStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Состояние изучения учебной карточки конкретным пользователем.
 * Хранит прогресс повторений и параметры алгоритма интервального
 * повторения, необходимые для определения следующей даты изучения.
 */
@Entity
@Table(name = "user_card_progress",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "card_id"}))
@Getter
@Setter
@NoArgsConstructor
public class UserCardProgress {

    /**
     * Уникальный идентификатор записи о прогрессе пользователя.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "progress_id")
    private Long id;

    /**
     * Пользователь, для которого сохраняется прогресс изучения.
     * Связь Many-to-One с сущностью User.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /**
     * Учебная карточка, прогресс изучения которой отслеживается.
     * Связь Many-to-One с сущностью Flashcard.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_id")
    private Flashcard card;

    /**
     * Текущий статус изучения карточки.
     * По умолчанию устанавливается NEW.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CardStatus status = CardStatus.NEW;

    /**
     * Количество успешных повторений подряд.
     */
    @Column(nullable = false)
    private int repetitions;

    /**
     * Продолжительность интервала повторения в полных днях.
     * Точная дата следующего повторения хранится в nextReviewAt.
     */
    @Column(name = "interval_days", nullable = false)
    private int intervalDays;

    /**
     * Коэффициент лёгкости запоминания карточки,
     * используемый алгоритмом интервального повторения SM-2.
     * Начальное значение составляет 2.5.
     */
    @Column(name = "ease_factor", nullable = false)
    private double easeFactor = 2.5;

    /**
     * Дата и время последнего повторения карточки.
     * Может отсутствовать, если карточка ещё не повторялась.
     */
    @Column(name = "last_reviewed_at")
    private Instant lastReviewedAt;

    /**
     * Дата и время следующего запланированного повторения карточки.
     */
    @Column(name = "next_review_at")
    private Instant nextReviewAt;
}
