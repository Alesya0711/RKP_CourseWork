package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.UserDeck;
import com.example.memorizer.domain.entity.UserDeckId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Репозиторий для работы с подписками пользователей на учебные колоды.
 * Использует составной первичный ключ UserDeckId и предоставляет
 * методы поиска связей между пользователями и колодами.
 */
public interface UserDeckRepository extends JpaRepository<UserDeck, UserDeckId> {

    /**
     * Находит все колоды, на которые подписан указанный пользователь.
     *
     * @param userId идентификатор пользователя
     * @return список подписок пользователя на учебные колоды
     */
    List<UserDeck> findByUserId(Long userId);

    /**
     * Находит всех пользователей, подписанных на указанную колоду.
     *
     * @param deckId идентификатор учебной колоды
     * @return список подписок пользователей на указанную колоду
     */
    List<UserDeck> findByDeckId(Long deckId);
}