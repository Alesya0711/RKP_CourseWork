package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Сущность журнала ответов пользователя во время учебных сессий.
 * Хранит историю ответов, результаты проверки и оценки качества
 * запоминания. Записи журнала используются для анализа прогресса
 * и адаптации алгоритма интервального повторения.
 * Соответствует таблице session_logs базы данных.
 */
@Entity
@Table(name = "session_logs")
@Getter
@Setter
@NoArgsConstructor
public class SessionLog {

    /**
     * Уникальный идентификатор записи журнала.
     * Генерируется автоматически при добавлении записи.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long id;

    /**
     * Учебная сессия, в рамках которой был дан ответ.
     * Связь Many-to-One с сущностью StudySession.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id")
    private StudySession session;

    /**
     * Карточка, на которую пользователь дал ответ.
     * Связь Many-to-One с сущностью Flashcard.
     * Может иметь значение null, если карточка была удалена,
     * при этом история ответа сохраняется.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "card_id")
    private Flashcard card;

    /**
     * Текст ответа, введённый пользователем.
     * Может содержать null, если ответ не предполагал ввод текста.
     */
    @Column(name = "user_input", columnDefinition = "TEXT")
    private String userInput;

    /**
     * Результат проверки ответа.
     * Значение true означает правильный ответ,
     * false — неправильный.
     */
    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    /**
     * Оценка качества ответа по шкале SM-2.
     * Принимает значения от 0 до 5 и используется
     * при расчёте интервалов повторения карточки.
     */
    @Column(name = "quality_grade", nullable = false)
    private short qualityGrade;

    /**
     * Дата и время выполнения повторения карточки.
     * По умолчанию устанавливается на момент создания объекта.
     */
    @Column(name = "reviewed_at", nullable = false)
    private Instant reviewedAt = Instant.now();
}