package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.UserCardProgressRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * Напоминания о повторении по e-mail.
 * <p>
 * Письмо получает пользователь, у которого напоминания включены, наступило заданное время (UTC),
 * есть карточки к повторению и сегодня письмо ещё не отправлялось. Если приложение было выключено
 * и время напоминания прошло более трёх часов назад, письмо за этот день не отправляется.
 */
@Slf4j
@Service
public class ReminderService {

    /** Насколько позже заданного времени ещё можно отправить напоминание, в минутах. */
    static final long LATE_WINDOW_MINUTES = 180;
    private static final ZoneId REMINDER_ZONE = ZoneId.of("Europe/Moscow");

    private final ProfileRepository profileRepository;
    private final UserCardProgressRepository progressRepository;
    private final MailGateway mailGateway;
    private final Clock clock;
    private final String baseUrl;

    public ReminderService(ProfileRepository profileRepository,
                           UserCardProgressRepository progressRepository,
                           MailGateway mailGateway,
                           Clock clock,
                           @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.profileRepository = profileRepository;
        this.progressRepository = progressRepository;
        this.mailGateway = mailGateway;
        this.clock = clock;
        this.baseUrl = baseUrl;
    }

    /**
     * Отправляет напоминания всем, кому они сейчас положены.
     * Ошибка отправки одному пользователю не мешает остальным; в этом случае письмо
     * будет отправлено при следующем запуске (пока не закончится допустимое окно).
     *
     * @return число отправленных писем
     */
    @Transactional
    public int sendDueReminders() {
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, REMINDER_ZONE);
        LocalTime time = LocalTime.ofInstant(now, REMINDER_ZONE).truncatedTo(ChronoUnit.MINUTES);

        int sent = 0;
        for (Profile profile : profileRepository.findForReminder(time, today)) {
            long minutesLate = Duration.between(profile.getReminderTime(), time).toMinutes();
            if (minutesLate > LATE_WINDOW_MINUTES) {
                continue;
            }
            long due = progressRepository.countDue(profile.getUserId(), now);
            if (due == 0) {
                continue;
            }
            try {
                mailGateway.send(profile.getEmail(), subject(due), body(profile, due, today));
                profile.setLastReminderDate(today);
                profileRepository.save(profile);
                sent++;
            } catch (RuntimeException e) {
                log.warn("Не удалось отправить напоминание пользователю {}: {}",
                        profile.getUser().getUsername(), e.getMessage());
            }
        }
        return sent;
    }

    /** Тестовое письмо на почту пользователя (без проверки времени и «не чаще раза в день»). */
    @Transactional(readOnly = true)
    public void sendTestReminder(Long userId) {
        Profile profile = profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Профиль не найден"));
        Instant now = clock.instant();
        long due = progressRepository.countDue(userId, now);
        String subject = "Тестовое письмо Memorizer";
        String body = due == 0
                ? "Это тестовое письмо. Настройка напоминаний работает.\n\nСейчас карточек к повторению нет."
                : "Это тестовое письмо. Настройка напоминаний работает.\n\n" + body(profile, due, LocalDate.ofInstant(now, REMINDER_ZONE));
        mailGateway.send(profile.getEmail(), subject, body);
    }

    String subject(long due) {
        return "Пора повторить карточки: " + due;
    }

    String body(Profile profile, long due, LocalDate today) {
        StringBuilder text = new StringBuilder();
        text.append("Здравствуйте, ").append(profile.getUser().getUsername()).append("!\n\n");
        text.append("У вас ").append(due).append(' ')
                .append(plural(due, "карточка", "карточки", "карточек")).append(" к повторению.\n");

        boolean activeToday = today.equals(profile.getLastActivityDate());
        if (profile.getCurrentStreak() > 0 && !activeToday) {
            text.append("Ваша серия: ").append(profile.getCurrentStreak()).append(' ')
                    .append(plural(profile.getCurrentStreak(), "день", "дня", "дней"))
                    .append(" подряд. Позанимайтесь сегодня, чтобы не потерять её.\n");
        }
        text.append("\nНачать повторение: ").append(baseUrl).append("/study\n");
        text.append("Настроить напоминания: ").append(baseUrl).append("/profile\n");
        return text.toString();
    }

    /** Склонение существительного по числу: 1 карточка, 2 карточки, 5 карточек. */
    static String plural(long n, String one, String few, String many) {
        long lastTwo = n % 100;
        long last = n % 10;
        if (lastTwo >= 11 && lastTwo <= 14) {
            return many;
        }
        if (last == 1) {
            return one;
        }
        if (last >= 2 && last <= 4) {
            return few;
        }
        return many;
    }
}
