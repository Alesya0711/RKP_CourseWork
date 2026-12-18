package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.domain.enums.CardStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий для работы с прогрессом изучения учебных карточек.
 * Предоставляет методы поиска состояния карточек пользователя,
 * получения карточек к повторению и управления записями прогресса.
 */
public interface UserCardProgressRepository extends JpaRepository<UserCardProgress, Long> {

    /**
     * Находит запись о прогрессе пользователя по указанной карточке.
     *
     * @param userId идентификатор пользователя
     * @param cardId идентификатор карточки
     * @return Optional с записью прогресса или пустой Optional,
     * если запись не найдена
     */
    Optional<UserCardProgress> findByUserIdAndCardId(Long userId, Long cardId);

    /**
     * Проверяет, существует ли запись о прогрессе пользователя
     * по указанной карточке.
     *
     * @param userId идентификатор пользователя
     * @param cardId идентификатор карточки
     * @return true, если запись существует, иначе false
     */
    boolean existsByUserIdAndCardId(Long userId, Long cardId);

    /**
     * Подсчитывает количество карточек пользователя с указанным статусом.
     *
     * @param userId идентификатор пользователя
     * @param status статус изучения карточки
     * @return количество карточек с указанным статусом
     */
    long countByUserIdAndStatus(Long userId, CardStatus status);

    /**
     * Получает весь прогресс пользователя вместе с соответствующими
     * карточками и учебными колодами.
     *
     * Используется для формирования статистики.
     *
     * @param userId идентификатор пользователя
     * @return список записей прогресса с загруженными карточками и колодами
     */
    @Query("select p from UserCardProgress p join fetch p.card c join fetch c.deck "
            + "where p.user.id = :userId")
    List<UserCardProgress> findAllWithCard(Long userId);

    /**
     * Находит карточки пользователя, срок повторения которых уже наступил.
     * Результат сортируется по времени следующего повторения.
     *
     * @param userId идентификатор пользователя
     * @param now текущие дата и время
     * @return список карточек, доступных для повторения
     */
    @Query("select p from UserCardProgress p join fetch p.card "
            + "where p.user.id = :userId and p.nextReviewAt <= :now "
            + "order by p.nextReviewAt")
    List<UserCardProgress> findDue(Long userId, Instant now);

    /**
     * Находит новые карточки пользователя, которые ещё ни разу
     * не предъявлялись для изучения.
     *
     * Количество возвращаемых записей ограничивается параметром Pageable,
     * что позволяет соблюдать дневной лимит новых карточек.
     *
     * @param userId идентификатор пользователя
     * @param pageable параметры ограничения и постраничного получения данных
     * @return список новых карточек в пределах заданного ограничения
     */
    @Query("select p from UserCardProgress p join fetch p.card "
            + "where p.user.id = :userId and p.status = com.example.memorizer.domain.enums.CardStatus.NEW "
            + "order by p.id")
    List<UserCardProgress> findNew(Long userId, Pageable pageable);

    /**
     * Подсчитывает количество карточек пользователя,
     * срок повторения которых уже наступил.
     *
     * Используется, в частности, при формировании напоминаний.
     *
     * @param userId идентификатор пользователя
     * @param now текущие дата и время
     * @return количество карточек, доступных для повторения
     */
    @Query("select count(p) from UserCardProgress p "
            + "where p.user.id = :userId and p.nextReviewAt <= :now")
    long countDue(Long userId, Instant now);

    /**
     * Удаляет все записи о прогрессе пользователя по карточкам
     * указанной колоды.
     *
     * Используется при отписке пользователя от колоды.
     *
     * @param userId идентификатор пользователя
     * @param deckId идентификатор учебной колоды
     */
    @Modifying
    @Query("DELETE FROM UserCardProgress p WHERE p.user.id = :userId AND p.card.deck.id = :deckId")
    void deleteByUserIdAndCardDeckId(@Param("userId") Long userId, @Param("deckId") Long deckId);
}