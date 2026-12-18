package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Репозиторий для работы с учебными карточками.
 * Предоставляет стандартные операции сохранения, поиска,
 * обновления и удаления записей сущности Flashcard.
 */
public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {

    /**
     * Находит все карточки, принадлежащие указанной колоде.
     *
     * @param deckId идентификатор учебной колоды
     * @return список карточек указанной колоды
     */
    List<Flashcard> findByDeckId(Long deckId);

    /**
     * Подсчитывает количество карточек в указанной колоде.
     *
     * @param deckId идентификатор учебной колоды
     * @return количество карточек в колоде
     */
    long countByDeckId(Long deckId);

    /**
     * Подсчитывает количество карточек указанного типа.
     *
     * @param cardTypeId идентификатор типа карточки
     * @return количество карточек данного типа
     */
    long countByCardTypeId(Long cardTypeId);
}