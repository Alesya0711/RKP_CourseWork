package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Сущность профиля пользователя.
 * Хранит контактные данные, настройки напоминаний
 * и статистику учебной активности пользователя.
 * Связана с сущностью User отношением один к одному.
 * Соответствует таблице profiles базы данных.
 */
@Entity
@Table(name = "profiles")
@Getter
@Setter
@NoArgsConstructor
public class Profile {

    /**
     * Идентификатор профиля.
     * Одновременно является первичным ключом и идентификатором пользователя.
     */
    @Id
    @Column(name = "user_id")
    private Long userId;

    /**
     * Пользователь, которому принадлежит профиль.
     * Связь One-to-One с сущностью User.
     * Аннотация MapsId обеспечивает использование идентификатора
     * пользователя в качестве идентификатора профиля.
     */
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /**
     * Адрес электронной почты пользователя.
     * Обязательное уникальное поле.
     */
    @Column(nullable = false, unique = true)
    private String email;

    /**
     * Текущая серия последовательных дней обучения.
     */
    @Column(name = "current_streak", nullable = false)
    private int currentStreak;

    /**
     * Максимальная серия последовательных дней обучения,
     * достигнутая пользователем.
     */
    @Column(name = "longest_streak", nullable = false)
    private int longestStreak;

    /**
     * Дата последней учебной активности пользователя.
     * Используется для расчёта текущей серии занятий.
     */
    @Column(name = "last_activity_date")
    private LocalDate lastActivityDate;

    /**
     * Количество очков опыта, накопленных пользователем.
     */
    @Column(name = "xp_points", nullable = false)
    private int xpPoints;

    /**
     * Максимальное количество новых карточек,
     * рекомендуемое пользователю для изучения за день.
     * Значение по умолчанию — 20.
     */
    @Column(name = "daily_new_cards", nullable = false)
    private int dailyNewCards = 20;

    /**
     * Признак включения автоматических напоминаний
     * о необходимости повторения учебных карточек.
     * По умолчанию напоминания включены.
     */
    @Column(name = "reminders_enabled", nullable = false)
    private boolean remindersEnabled = true;

    /**
     * Время ежедневной отправки напоминания.
     * Хранится в часовом поясе UTC.
     */
    @Column(name = "reminder_time")
    private LocalTime reminderTime;

    /**
     * Дата последнего отправленного напоминания.
     * Используется для ограничения частоты отправки
     * напоминаний — не более одного письма в день.
     */
    @Column(name = "last_reminder_date")
    private LocalDate lastReminderDate;

    /**
     * Дата и время создания профиля.
     * Автоматически устанавливается Hibernate при добавлении записи
     * и не изменяется впоследствии.
     */
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}