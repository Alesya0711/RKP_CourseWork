package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.Deck;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
/**
 * Репозиторий для работы с учебными колодами.
 * Предоставляет стандартные операции сохранения, поиска,
 * обновления и удаления записей сущности Deck.
 */
public interface DeckRepository extends JpaRepository<Deck, Long> {

    /**
     * Находит все колоды, принадлежащие указанному пользователю.
     *
     * @param ownerId идентификатор владельца колод
     * @return список колод указанного пользователя
     */
    List<Deck> findByOwnerId(Long ownerId);

    /**
     * Находит все колоды, отмеченные как публичные.
     *
     * @return список публичных учебных колод
     */
    List<Deck> findByPublicDeckTrue();
}
