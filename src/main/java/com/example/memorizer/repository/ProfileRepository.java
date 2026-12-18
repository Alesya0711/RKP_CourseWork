package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.Profile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий для работы с профилями пользователей.
 * Предоставляет методы поиска профилей, проверки уникальности
 * электронной почты и получения пользователей для отправки напоминаний.
 */
public interface ProfileRepository extends JpaRepository<Profile, Long> {

    /**
     * Находит профиль по адресу электронной почты.
     *
     * @param email адрес электронной почты
     * @return Optional с найденным профилем или пустое значение,
     * если профиль не найден
     */
    Optional<Profile> findByEmail(String email);

    /**
     * Проверяет, существует ли профиль с указанным адресом
     * электронной почты.
     *
     * @param email адрес электронной почты
     * @return true, если профиль существует, иначе false
     */
    boolean existsByEmail(String email);

    /**
     * Находит профили пользователей, которым необходимо отправить
     * напоминание о повторении учебных карточек.
     *
     * Учитываются только профили с включёнными напоминаниями,
     * активной учётной записью, заданным временем напоминания,
     * которое уже наступило, и отсутствием отправленного сегодня письма.
     *
     * @param now текущее время
     * @param today текущая дата
     * @return список профилей, подходящих для отправки напоминания
     */
    @Query("select p from Profile p join fetch p.user u "
            + "where p.remindersEnabled = true and u.active = true "
            + "and p.reminderTime is not null and p.reminderTime <= :now "
            + "and (p.lastReminderDate is null or p.lastReminderDate < :today)")
    List<Profile> findForReminder(
            @Param("now") LocalTime now,
            @Param("today") LocalDate today
    );
}