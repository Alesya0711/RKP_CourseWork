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
 * Связь между пользователем и учебной колодой, на которую он подписан.
 * Составной первичный ключ включает идентификаторы пользователя и колоды.
 */
@Entity
@Table(name = "user_decks")
@IdClass(UserDeckId.class)
@Getter
@Setter
@NoArgsConstructor
public class UserDeck {

    /** Идентификатор пользователя. */
    @Id
    @Column(name = "user_id")
    private Long userId;

    /** Идентификатор учебной колоды. */
    @Id
    @Column(name = "deck_id")
    private Long deckId;

    /** Дата и время оформления подписки. */
    @CreationTimestamp
    @Column(name = "subscribed_at", nullable = false, updatable = false)
    private Instant subscribedAt;

    /**
     * Создаёт запись о подписке пользователя на колоду.
     *
     * @param userId идентификатор пользователя
     * @param deckId идентификатор колоды
     */
    public UserDeck(Long userId, Long deckId) {
        this.userId = userId;
        this.deckId = deckId;
    }
}