package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.SessionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

/**
 * Репозиторий для работы с записями ответов пользователей
 * в рамках сессий повторения учебных карточек.
 * Предоставляет методы поиска ответов и получения данных
 * для пользовательской статистики и административных отчётов.
 */
public interface SessionLogRepository extends JpaRepository<SessionLog, Long> {

    /**
     * Находит все записи ответов, относящиеся к указанной сессии.
     *
     * @param sessionId идентификатор сессии повторения
     * @return список записей ответов в рамках сессии
     */
    List<SessionLog> findBySessionId(Long sessionId);

    /**
     * Находит пять последних ответов пользователя
     * по указанной учебной карточке.
     *
     * @param userId идентификатор пользователя
     * @param cardId идентификатор учебной карточки
     * @return список последних записей ответов,
     * отсортированных по времени выполнения в обратном порядке
     */
    List<SessionLog> findTop5BySession_User_IdAndCard_IdOrderByReviewedAtDesc(
            Long userId,
            Long cardId
    );

    /**
     * Подсчитывает общее количество ответов пользователя
     * во всех сессиях повторения.
     *
     * @param userId идентификатор пользователя
     * @return общее количество записей ответов пользователя
     */
    long countBySessionUserId(Long userId);

    /**
     * Получает записи ответов пользователя за указанный период.
     * Дополнительно загружает связанные учебные карточки и колоды
     * для формирования статистики и отчётов.
     *
     * @param userId идентификатор пользователя
     * @param from начало периода включительно
     * @param to окончание периода исключительно
     * @return список записей ответов за указанный период,
     * отсортированных по времени выполнения
     */
    @Query("select l from SessionLog l left join fetch l.card c left join fetch c.deck "
            + "where l.session.user.id = :userId and l.reviewedAt >= :from and l.reviewedAt < :to "
            + "order by l.reviewedAt")
    List<SessionLog> findForReport(Long userId, Instant from, Instant to);

    /**
     * Получает статистику повторений по каждому пользователю
     * за указанный период для административного отчёта.
     * Для каждого пользователя рассчитывается общее количество
     * ответов и количество правильных ответов.
     *
     * @param from начало периода включительно
     * @param to окончание периода исключительно
     * @return список массивов Object[], содержащих:
     * идентификатор пользователя, количество ответов
     * и количество правильных ответов
     */
    @Query("select l.session.user.id, count(l), sum(case when l.correct = true then 1 else 0 end) "
            + "from SessionLog l where l.reviewedAt >= :from and l.reviewedAt < :to "
            + "group by l.session.user.id")
    List<Object[]> reviewStatsByUser(Instant from, Instant to);
}