package com.example.memorizer.domain.entity;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * Составной первичный ключ сущности UserFavorite.
 * Формируется из идентификаторов пользователя и учебной карточки.
 *
 * Реализует Serializable и использует equals() и hashCode()
 * для корректного сравнения ключей.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class UserFavoriteId implements Serializable {
    /**
     * Идентификатор пользователя.
     */
    private Long userId;

    /**
     * Идентификатор учебной карточки.
     */
    private Long cardId;
}
