package com.example.memorizer.service;

import com.example.memorizer.domain.CardTypeNames;
import com.example.memorizer.domain.entity.CardType;
import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.SessionLog;
import com.example.memorizer.domain.entity.StudySession;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.dto.AnswerResult;
import com.example.memorizer.dto.SessionSummary;
import com.example.memorizer.repository.FlashcardRepository;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.StudySessionRepository;
import com.example.memorizer.repository.UserCardProgressRepository;
import com.example.memorizer.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StudyServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-02T10:00:00Z");
    private static final Long USER = 1L;
    private static final Long DECK = 2L; // 1. ДОБАВЛЕНА КОНСТАНТА КОЛОДЫ

    @Mock
    private StudySessionRepository sessionRepository;
    @Mock
    private SessionLogRepository logRepository;
    @Mock
    private UserCardProgressRepository progressRepository;
    @Mock
    private FlashcardRepository flashcardRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AchievementService achievementService;

    private StudyService service;
    private Profile profile;
    private CardType basic;
    private CardType typed;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new StudyService(sessionRepository, logRepository, progressRepository, flashcardRepository,
                profileRepository, userRepository, new Sm2Calculator(), new AnswerChecker(),
                achievementService, clock);

        profile = new Profile();
        profile.setDailyNewCards(2);
        profile.setCurrentStreak(3);
        profile.setLongestStreak(3);
        profile.setUserId(USER);
        when(profileRepository.findById(USER)).thenReturn(Optional.of(profile));

        basic = new CardType();
        basic.setName(CardTypeNames.BASIC);
        typed = new CardType();
        typed.setName(CardTypeNames.TYPED);

        User user = new User();
        user.setId(USER);
        when(userRepository.getReferenceById(USER)).thenReturn(user);
        when(sessionRepository.save(any(StudySession.class))).thenAnswer(inv -> {
            StudySession s = inv.getArgument(0);
            s.setId(100L);
            return s;
        });
        when(sessionRepository.getReferenceById(100L)).thenReturn(new StudySession());
    }

    private Flashcard card(Long id, CardType type, String answer, String expected) {
        Flashcard c = new Flashcard();
        c.setId(id);
        c.setCardType(type);
        c.setQuestion("Вопрос " + id);
        c.setAnswer(answer);
        c.setExpectedAnswer(expected);
        return c;
    }

    private UserCardProgress progressFor(Flashcard card) {
        UserCardProgress p = new UserCardProgress();
        p.setCard(card);
        return p;
    }

    // ---------- start ----------

    @Test
    void start_buildsQueueFromDueCardsThenNewCards() {
        when(progressRepository.findDue(USER, NOW)).thenReturn(List.of(
                progressFor(card(10L, basic, "a", null)), progressFor(card(11L, basic, "b", null))));
        when(progressRepository.findNew(eq(USER), any())).thenReturn(List.of(
                progressFor(card(12L, basic, "c", null))));

        // 2. ИСПРАВЛЕНО: передаем null, чтобы протестировать умный алгоритм SM-2
        Optional<StudySessionState> state = service.start(USER, null);

        assertThat(state).isPresent();
        assertThat(state.get().getCardIds()).containsExactly(10L, 11L, 12L);
        assertThat(state.get().getSessionId()).isEqualTo(100L);
    }

    @Test
    void start_withDeckId_buildsQueueFromAllDeckCards() {
        // 3. ДОБАВЛЕНО: тест для форсированного запуска конкретной колоды
        when(flashcardRepository.findByDeckId(DECK)).thenReturn(List.of(
                card(20L, basic, "q1", null),
                card(21L, basic, "q2", null)));

        // Передаем DECK, ожидаем игнорирование прогресса и загрузку всех карт колоды
        Optional<StudySessionState> state = service.start(USER, DECK);

        assertThat(state).isPresent();
        assertThat(state.get().getCardIds()).containsExactly(20L, 21L);
        assertThat(state.get().getSessionId()).isEqualTo(100L);
    }

    @Test
    void start_withoutCards_createsNoSession() {
        when(progressRepository.findDue(USER, NOW)).thenReturn(List.of());
        when(progressRepository.findNew(eq(USER), any())).thenReturn(List.of());

        // 4. ИСПРАВЛЕНО: передаем null вторым параметром
        assertThat(service.start(USER, null)).isEmpty();

        verify(sessionRepository, never()).save(any());
    }

    // ---------- answer ----------

    @Test
    void answer_basicCard_appliesSm2AndWritesLog() {
        Flashcard c = card(10L, basic, "Париж", null);
        UserCardProgress progress = progressFor(c);
        when(flashcardRepository.findById(10L)).thenReturn(Optional.of(c));
        when(progressRepository.findByUserIdAndCardId(USER, 10L)).thenReturn(Optional.of(progress));
        StudySessionState state = new StudySessionState(100L, List.of(10L));

        AnswerResult result = service.answer(state, USER, 10L, AnswerGrade.REMEMBERED, null);

        assertThat(result.isCorrect()).isTrue();
        assertThat(progress.getRepetitions()).isEqualTo(1);
        assertThat(progress.getIntervalDays()).isZero();
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plus(30, ChronoUnit.MINUTES));

        ArgumentCaptor<SessionLog> captor = ArgumentCaptor.forClass(SessionLog.class);
        verify(logRepository).save(captor.capture());
        assertThat(captor.getValue().getQualityGrade()).isEqualTo((short) 5);
        assertThat(captor.getValue().isCorrect()).isTrue();

        assertThat(state.getAnswered()).isEqualTo(1);
        assertThat(state.getCorrect()).isEqualTo(1);
        assertThat(state.getXpEarned()).isEqualTo(10);
        assertThat(state.isExhausted()).isTrue();
    }

    @Test
    void answer_usesRecentHistoryToAdjustFourthInterval() {
        Flashcard c = card(10L, basic, "Париж", null);
        UserCardProgress progress = progressFor(c);
        progress.setRepetitions(3);
        progress.setIntervalDays(3);

        SessionLog newest = new SessionLog();
        newest.setQualityGrade((short) 5);
        SessionLog middle = new SessionLog();
        middle.setQualityGrade((short) 5);
        SessionLog oldest = new SessionLog();
        oldest.setQualityGrade((short) 5);
        when(logRepository.findTop5BySession_User_IdAndCard_IdOrderByReviewedAtDesc(USER, 10L))
                .thenReturn(List.of(newest, middle, oldest));
        when(flashcardRepository.findById(10L)).thenReturn(Optional.of(c));
        when(progressRepository.findByUserIdAndCardId(USER, 10L)).thenReturn(Optional.of(progress));

        service.answer(new StudySessionState(100L, List.of(10L)), USER, 10L,
                AnswerGrade.REMEMBERED, null);

        long expectedMillis = Math.round(ChronoUnit.DAYS.getDuration().toMillis() * 7 * 1.15);
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plusMillis(expectedMillis));
    }

    @Test
    void answer_forgottenCard_resetsProgress() {
        Flashcard c = card(10L, basic, "Париж", null);
        UserCardProgress progress = progressFor(c);
        progress.setRepetitions(4);
        progress.setIntervalDays(20);
        when(flashcardRepository.findById(10L)).thenReturn(Optional.of(c));
        when(progressRepository.findByUserIdAndCardId(USER, 10L)).thenReturn(Optional.of(progress));
        StudySessionState state = new StudySessionState(100L, List.of(10L));

        AnswerResult result = service.answer(state, USER, 10L, AnswerGrade.FORGOT, null);

        assertThat(result.isCorrect()).isFalse();
        assertThat(progress.getRepetitions()).isZero();
        assertThat(progress.getIntervalDays()).isZero();
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plus(30, ChronoUnit.MINUTES));
        assertThat(state.getCorrect()).isZero();
        assertThat(state.getXpEarned()).isEqualTo(1);
    }

    @Test
    void answer_typedCard_isCheckedBySystem() {
        Flashcard c = card(11L, typed, "Париж", "Париж");
        UserCardProgress progress = progressFor(c);
        when(flashcardRepository.findById(11L)).thenReturn(Optional.of(c));
        when(progressRepository.findByUserIdAndCardId(USER, 11L)).thenReturn(Optional.of(progress));

        StudySessionState okState = new StudySessionState(100L, List.of(11L));
        AnswerResult ok = service.answer(okState, USER, 11L, null, " париж ");
        assertThat(ok.isCorrect()).isTrue();
        assertThat(ok.isTyped()).isTrue();

        StudySessionState badState = new StudySessionState(100L, List.of(11L));
        AnswerResult bad = service.answer(badState, USER, 11L, AnswerGrade.REMEMBERED, "Лондон");
        assertThat(bad.isCorrect()).isFalse();   // выбранная оценка игнорируется
        assertThat(bad.getGrade()).isEqualTo(AnswerGrade.FORGOT);
        assertThat(bad.getCorrectAnswer()).isEqualTo("Париж");
    }

    @Test
    void answer_basicCardWithoutGrade_isRejected() {
        Flashcard c = card(10L, basic, "Париж", null);
        when(flashcardRepository.findById(10L)).thenReturn(Optional.of(c));
        StudySessionState state = new StudySessionState(100L, List.of(10L));

        assertThatThrownBy(() -> service.answer(state, USER, 10L, null, null))
                .isInstanceOf(IllegalArgumentException.class);

        verify(logRepository, never()).save(any());
    }

    // ---------- finish ----------

    private StudySessionState answeredState(int answered, int correct, int xp) {
        StudySessionState state = new StudySessionState(100L, List.of(1L, 2L, 3L));
        for (int i = 0; i < answered; i++) {
            state.recordAnswer(i < correct, i < correct ? xp / Math.max(correct, 1) : 1);
        }
        return state;
    }

    @Test
    void finish_continuesStreakWhenLastActivityWasYesterday() {
        profile.setLastActivityDate(LocalDate.of(2026, 11, 1));
        profile.setXpPoints(20);
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(new StudySession()));
        when(achievementService.awardEarned(eq(USER), any())).thenReturn(List.of("Неделя без пропусков"));
        StudySessionState state = answeredState(2, 2, 20);

        SessionSummary summary = service.finish(state, USER);

        assertThat(profile.getCurrentStreak()).isEqualTo(4);
        assertThat(profile.getLongestStreak()).isEqualTo(4);
        assertThat(profile.getLastActivityDate()).isEqualTo(LocalDate.of(2026, 11, 2));
        assertThat(profile.getXpPoints()).isEqualTo(40);
        assertThat(summary.getAnswered()).isEqualTo(2);
        assertThat(summary.getNewAchievements()).containsExactly("Неделя без пропусков");
        verify(profileRepository).save(profile);
    }

    @Test
    void finish_resetsStreakAfterMissedDay() {
        profile.setLastActivityDate(LocalDate.of(2026, 10, 28));
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(new StudySession()));
        when(achievementService.awardEarned(eq(USER), any())).thenReturn(List.of());

        service.finish(answeredState(1, 1, 10), USER);

        assertThat(profile.getCurrentStreak()).isEqualTo(1);
        assertThat(profile.getLongestStreak()).isEqualTo(3);   // рекорд сохраняется
    }

    @Test
    void finish_sameDayKeepsStreak() {
        profile.setLastActivityDate(LocalDate.of(2026, 11, 2));
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(new StudySession()));
        when(achievementService.awardEarned(eq(USER), any())).thenReturn(List.of());

        service.finish(answeredState(1, 1, 10), USER);

        assertThat(profile.getCurrentStreak()).isEqualTo(3);
    }

    @Test
    void finish_withoutAnswers_deletesSessionAndKeepsProfile() {
        StudySession session = new StudySession();
        when(sessionRepository.findById(100L)).thenReturn(Optional.of(session));

        SessionSummary summary = service.finish(new StudySessionState(100L, List.of(1L)), USER);

        assertThat(summary.getAnswered()).isZero();
        verify(sessionRepository).delete(session);
        verify(profileRepository, never()).save(any());
    }
}
