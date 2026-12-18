package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.UserCardProgressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mail.MailSendException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReminderServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-02T09:10:30Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 2);

    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private UserCardProgressRepository progressRepository;
    @Mock
    private MailGateway mailGateway;

    private ReminderService service;

    @BeforeEach
    void setUp() {
        service = new ReminderService(profileRepository, progressRepository, mailGateway,
                Clock.fixed(NOW, ZoneOffset.UTC), "http://localhost:8080");
    }

    private Profile profile(Long id, String username, String email, LocalTime reminderTime) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        Profile p = new Profile();
        p.setUserId(id);
        p.setUser(user);
        p.setEmail(email);
        p.setReminderTime(reminderTime);
        return p;
    }

    private void candidates(Profile... profiles) {
        when(profileRepository.findForReminder(eq(LocalTime.of(9, 10)), eq(TODAY))).thenReturn(List.of(profiles));
    }

    @Test
    void sendsReminderAndMarksItAsSentToday() {
        Profile anna = profile(1L, "anna", "anna@x.ru", LocalTime.of(9, 0));
        candidates(anna);
        when(progressRepository.countDue(1L, NOW)).thenReturn(3L);

        int sent = service.sendDueReminders();

        assertThat(sent).isEqualTo(1);
        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailGateway).send(eq("anna@x.ru"), subject.capture(), body.capture());
        assertThat(subject.getValue()).contains("3");
        assertThat(body.getValue()).contains("anna").contains("3 карточки")
                .contains("http://localhost:8080/study").contains("http://localhost:8080/profile");
        assertThat(anna.getLastReminderDate()).isEqualTo(TODAY);
        verify(profileRepository).save(anna);
    }

    @Test
    void doesNotSendWhenNothingIsDue() {
        Profile anna = profile(1L, "anna", "anna@x.ru", LocalTime.of(9, 0));
        candidates(anna);
        when(progressRepository.countDue(1L, NOW)).thenReturn(0L);

        assertThat(service.sendDueReminders()).isZero();

        verify(mailGateway, never()).send(anyString(), anyString(), anyString());
        assertThat(anna.getLastReminderDate()).isNull();
    }

    @Test
    void skipsRemindersThatAreMoreThanThreeHoursLate() {
        Profile late = profile(1L, "anna", "anna@x.ru", LocalTime.of(5, 0));   // опоздание 4 ч 10 мин
        candidates(late);
        when(progressRepository.countDue(1L, NOW)).thenReturn(5L);

        assertThat(service.sendDueReminders()).isZero();

        verify(mailGateway, never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void sendsReminderWithinLateWindow() {
        Profile slightlyLate = profile(1L, "anna", "anna@x.ru", LocalTime.of(6, 30));   // опоздание 2 ч 40 мин
        candidates(slightlyLate);
        when(progressRepository.countDue(1L, NOW)).thenReturn(5L);

        assertThat(service.sendDueReminders()).isEqualTo(1);
    }

    @Test
    void mailFailureDoesNotStopOtherUsersAndIsNotMarkedAsSent() {
        Profile broken = profile(1L, "broken", "broken@x.ru", LocalTime.of(9, 0));
        Profile ok = profile(2L, "ok", "ok@x.ru", LocalTime.of(9, 0));
        candidates(broken, ok);
        when(progressRepository.countDue(any(), eq(NOW))).thenReturn(2L);
        doThrow(new MailSendException("SMTP недоступен")).when(mailGateway)
                .send(eq("broken@x.ru"), anyString(), anyString());

        int sent = service.sendDueReminders();

        assertThat(sent).isEqualTo(1);
        assertThat(broken.getLastReminderDate()).isNull();
        assertThat(ok.getLastReminderDate()).isEqualTo(TODAY);
    }

    @Test
    void mentionsStreakWhenUserHasNotStudiedToday() {
        Profile anna = profile(1L, "anna", "anna@x.ru", LocalTime.of(9, 0));
        anna.setCurrentStreak(5);
        anna.setLastActivityDate(TODAY.minusDays(1));

        String body = service.body(anna, 2, TODAY);

        assertThat(body).contains("2 карточки").contains("5 дней подряд");
    }

    @Test
    void doesNotMentionStreakWhenUserAlreadyStudiedToday() {
        Profile anna = profile(1L, "anna", "anna@x.ru", LocalTime.of(9, 0));
        anna.setCurrentStreak(5);
        anna.setLastActivityDate(TODAY);

        assertThat(service.body(anna, 2, TODAY)).doesNotContain("серия");
    }

    @Test
    void pluralFormsFollowRussianRules() {
        assertThat(ReminderService.plural(1, "карточка", "карточки", "карточек")).isEqualTo("карточка");
        assertThat(ReminderService.plural(2, "карточка", "карточки", "карточек")).isEqualTo("карточки");
        assertThat(ReminderService.plural(5, "карточка", "карточки", "карточек")).isEqualTo("карточек");
        assertThat(ReminderService.plural(11, "карточка", "карточки", "карточек")).isEqualTo("карточек");
        assertThat(ReminderService.plural(21, "карточка", "карточки", "карточек")).isEqualTo("карточка");
        assertThat(ReminderService.plural(24, "карточка", "карточки", "карточек")).isEqualTo("карточки");
        assertThat(ReminderService.plural(112, "карточка", "карточки", "карточек")).isEqualTo("карточек");
    }

    @Test
    void testReminderIsSentRegardlessOfTimeAndDailyLimit() {
        Profile anna = profile(1L, "anna", "anna@x.ru", LocalTime.of(23, 0));
        anna.setLastReminderDate(TODAY);
        when(profileRepository.findById(1L)).thenReturn(Optional.of(anna));
        when(progressRepository.countDue(1L, NOW)).thenReturn(0L);

        service.sendTestReminder(1L);

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(mailGateway).send(eq("anna@x.ru"), eq("Тестовое письмо Memorizer"), body.capture());
        assertThat(body.getValue()).contains("тестовое").contains("нет");
    }
}
