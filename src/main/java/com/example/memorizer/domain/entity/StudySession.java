package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Сессия повторения учебных карточек.
 * Хранит информацию об одном занятии пользователя:
 * время начала, время завершения и количество карточек.
 */
@Entity
@Table(name = "study_sessions")
@Getter
@Setter
@NoArgsConstructor
public class StudySession {

    /**
     * Уникальный идентификатор сессии повторения.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "session_id")
    private Long id;

    /**
     * Пользователь, которому принадлежит сессия.
     * Связь Many-to-One с сущностью User.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /**
     * Дата и время начала сессии.
     * По умолчанию устанавливается текущий момент создания объекта.
     */
    @Column(name = "start_time", nullable = false)
    private Instant startTime = Instant.now();

    /**
     * Дата и время завершения сессии.
     * Остаётся null, пока занятие не завершено.
     */
    @Column(name = "end_time")
    private Instant endTime;

    /**
     * Общее количество карточек, предусмотренных для повторения
     * в рамках данной сессии.
     */
    @Column(name = "total_cards", nullable = false)
    private int totalCards;
}
