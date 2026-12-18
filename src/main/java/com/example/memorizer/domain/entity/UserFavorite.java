package com.example.memorizer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * Связь между пользователем и добавленной им в избранное карточкой.
 *
 * Составной первичный ключ включает идентификаторы пользователя
 * и учебной карточки. Время добавления автоматически заполняется Hibernate.
 */
@Entity
@Table(name = "user_favorites")
@IdClass(UserFavoriteId.class)
@Getter
@Setter
@NoArgsConstructor
public class UserFavorite {

    /** Идентификатор пользователя. */
    @Id
    @Column(name = "user_id")
    private Long userId;

    /** Идентификатор карточки, добавленной в избранное. */
    @Id
    @Column(name = "card_id")
    private Long cardId;

    /** Дата и время добавления карточки в избранное. */
    @CreationTimestamp
    @Column(name = "added_at", nullable = false, updatable = false)
    private Instant addedAt;

    /**
     * Создаёт запись об избранной карточке пользователя.
     *
     * @param userId идентификатор пользователя
     * @param cardId идентификатор карточки
     */
    public UserFavorite(Long userId, Long cardId) {
        this.userId = userId;
        this.cardId = cardId;
    }
}