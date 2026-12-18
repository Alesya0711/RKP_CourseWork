package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

/**
 * Репозиторий для работы с сессиями повторения учебных карточек.
 * Предоставляет методы получения истории занятий пользователя
 * и формирования статистики для административных отчётов.
 */
public interface StudySessionRepository extends JpaRepository<StudySession, Long> {

    /**
     * Находит все сессии повторения указанного пользователя,
     * отсортированные по времени начала в обратном порядке.
     *
     * @param userId идентификатор пользователя
     * @return список сессий пользователя от новых к старым
     */
    List<StudySession> findByUserIdOrderByStartTimeDesc(Long userId);

    /**
     * Подсчитывает количество завершённых сессий каждого пользователя
     * за указанный период для административного отчёта.
     *
     * Учитываются только сессии, у которых задано время завершения.
     *
     * @param from начало периода включительно
     * @param to окончание периода исключительно
     * @return список массивов Object[], содержащих идентификатор
     * пользователя и количество завершённых им сессий
     */
    @Query("select s.user.id, count(s) from StudySession s "
            + "where s.startTime >= :from and s.startTime < :to and s.endTime is not null "
            + "group by s.user.id")
    List<Object[]> countFinishedByUser(Instant from, Instant to);
}