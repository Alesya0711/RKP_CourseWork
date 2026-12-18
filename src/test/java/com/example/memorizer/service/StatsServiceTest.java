package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Deck;
import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.SessionLog;
import com.example.memorizer.domain.entity.StudySession;
import com.example.memorizer.domain.entity.Tag;
import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.domain.enums.CardStatus;
import com.example.memorizer.dto.StatsFilter;
import com.example.memorizer.dto.StatsReport;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.UserCardProgressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StatsServiceTest {

    private static final Long USER = 1L;
    private static final Instant NOW = Instant.parse("2026-11-02T10:00:00Z");

    @Mock
    private SessionLogRepository logRepository;
    @Mock
    private UserCardProgressRepository progressRepository;

    private StatsService service;
    private Flashcard englishCard;
    private Flashcard englishCard2;
    private Flashcard biologyCard;

    @BeforeEach
    void setUp() {
        service = new StatsService(logRepository, progressRepository, Clock.fixed(NOW, ZoneOffset.UTC));

        Deck english = deck(1L, "Английский");
        Deck biology = deck(2L, "Биология");
        Tag verbs = new Tag();
        verbs.setName("verbs");
        englishCard = card(10L, english);
        englishCard.getTags().add(verbs);
        englishCard2 = card(11L, english);
        biologyCard = card(20L, biology);

        when(progressRepository.findAllWithCard(USER)).thenReturn(List.of(
                progress(englishCard, CardStatus.REVIEW),
                progress(englishCard2, CardStatus.LEARNING),
                progress(biologyCard, CardStatus.NEW)));

        StudySession s1 = session(1L);
        StudySession s2 = session(2L);
        List<SessionLog> logs = new ArrayList<>();
        logs.add(log(s1, englishCard, true, "2026-11-01T09:00:00Z"));
        logs.add(log(s1, englishCard, false, "2026-11-01T09:05:00Z"));
        logs.add(log(s2, biologyCard, true, "2026-11-02T08:00:00Z"));
        when(logRepository.findForReport(eq(USER), any(), any())).thenReturn(logs);
    }

    private Deck deck(Long id, String title) {
        Deck d = new Deck();
        d.setId(id);
        d.setTitle(title);
        return d;
    }

    private Flashcard card(Long id, Deck deck) {
        Flashcard c = new Flashcard();
        c.setId(id);
        c.setDeck(deck);
        c.setQuestion("Вопрос " + id);
        return c;
    }

    private UserCardProgress progress(Flashcard card, CardStatus status) {
        UserCardProgress p = new UserCardProgress();
        p.setCard(card);
        p.setStatus(status);
        return p;
    }

    private StudySession session(Long id) {
        StudySession s = new StudySession();
        s.setId(id);
        return s;
    }

    private SessionLog log(StudySession session, Flashcard card, boolean correct, String time) {
        SessionLog l = new SessionLog();
        l.setSession(session);
        l.setCard(card);
        l.setCorrect(correct);
        l.setReviewedAt(Instant.parse(time));
        return l;
    }

    @Test
    void build_countsReviewsAccuracySessionsAndActiveDays() {
        StatsReport r = service.build(USER, new StatsFilter());

        assertThat(r.getTotalReviews()).isEqualTo(3);
        assertThat(r.getCorrectReviews()).isEqualTo(2);
        assertThat(r.getAccuracy()).isEqualTo(67);
        assertThat(r.getSessions()).isEqualTo(2);
        assertThat(r.getActiveDays()).isEqualTo(2);
        assertThat(r.getJournal()).hasSize(3);
    }

    @Test
    void build_fillsEveryDayOfPeriodIncludingEmptyOnes() {
        StatsReport r = service.build(USER, new StatsFilter());

        assertThat(r.getDaily()).hasSize(30);
        assertThat(r.getDaily().get(0).getDate()).isEqualTo(LocalDate.of(2026, 10, 4));
        assertThat(r.getDaily().get(0).getReviews()).isZero();
        assertThat(r.getDaily().get(28).getReviews()).isEqualTo(2);   // 01.11
        assertThat(r.getDaily().get(29).getReviews()).isEqualTo(1);   // 02.11
    }

    @Test
    void build_countsCardStatusesAndLearnedPercent() {
        StatsReport r = service.build(USER, new StatsFilter());

        assertThat(r.getCardsTotal()).isEqualTo(3);
        assertThat(r.getCardsNew()).isEqualTo(1);
        assertThat(r.getCardsLearning()).isEqualTo(1);
        assertThat(r.getCardsReview()).isEqualTo(1);
        assertThat(r.getLearnedPercent()).isEqualTo(33);
    }

    @Test
    void build_groupsByDeckAndOffersFilterOptions() {
        StatsReport r = service.build(USER, new StatsFilter());

        assertThat(r.getByDeck()).hasSize(2);
        assertThat(r.getByDeck().get(0).getDeckTitle()).isEqualTo("Английский");
        assertThat(r.getByDeck().get(0).getReviews()).isEqualTo(2);
        assertThat(r.getDeckOptions()).extracting("title").containsExactly("Английский", "Биология");
        assertThat(r.getTagOptions()).containsExactly("verbs");
    }

    @Test
    void build_deckFilterLimitsReviewsAndCards() {
        StatsFilter filter = new StatsFilter();
        filter.setDeckId(2L);

        StatsReport r = service.build(USER, filter);

        assertThat(r.getTotalReviews()).isEqualTo(1);
        assertThat(r.getCardsTotal()).isEqualTo(1);
        assertThat(r.getDeckTitle()).isEqualTo("Биология");
    }

    @Test
    void build_tagFilterLimitsToTaggedCards() {
        StatsFilter filter = new StatsFilter();
        filter.setTag("verbs");

        StatsReport r = service.build(USER, filter);

        assertThat(r.getTotalReviews()).isEqualTo(2);
        assertThat(r.getCardsTotal()).isEqualTo(1);
    }

    @Test
    void build_logsOfDeletedCardsAreCountedOnlyWithoutFilter() {
        SessionLog deleted = log(session(3L), null, true, "2026-11-02T09:00:00Z");
        List<SessionLog> logs = new ArrayList<>(logRepository.findForReport(USER, NOW, NOW));
        logs.add(deleted);
        when(logRepository.findForReport(eq(USER), any(), any())).thenReturn(logs);

        assertThat(service.build(USER, new StatsFilter()).getTotalReviews()).isEqualTo(4);

        StatsFilter filter = new StatsFilter();
        filter.setDeckId(1L);
        assertThat(service.build(USER, filter).getTotalReviews()).isEqualTo(2);
    }

    @Test
    void normalize_setsDefaultPeriodOfThirtyDays() {
        StatsFilter f = service.normalize(new StatsFilter());

        assertThat(f.getTo()).isEqualTo(LocalDate.of(2026, 11, 2));
        assertThat(f.getFrom()).isEqualTo(LocalDate.of(2026, 10, 4));
    }

    @Test
    void normalize_fixesReversedAndTooLongPeriods() {
        StatsFilter reversed = new StatsFilter();
        reversed.setFrom(LocalDate.of(2026, 11, 10));
        reversed.setTo(LocalDate.of(2026, 11, 1));
        StatsFilter fixed = service.normalize(reversed);
        assertThat(fixed.getFrom()).isEqualTo(LocalDate.of(2026, 11, 1));

        StatsFilter tooLong = new StatsFilter();
        tooLong.setFrom(LocalDate.of(2020, 1, 1));
        tooLong.setTo(LocalDate.of(2026, 11, 1));
        StatsFilter clamped = service.normalize(tooLong);
        assertThat(clamped.getFrom()).isEqualTo(LocalDate.of(2026, 11, 1).minusDays(StatsService.MAX_DAYS - 1L));
    }

    @Test
    void normalize_blankTagMeansNoTagFilter() {
        StatsFilter f = new StatsFilter();
        f.setTag("   ");

        assertThat(service.normalize(f).getTag()).isNull();
    }

    @Test
    void percent_handlesZeroTotal() {
        assertThat(StatsService.percent(0, 0)).isZero();
        assertThat(StatsService.percent(1, 3)).isEqualTo(33);
        assertThat(StatsService.percent(2, 3)).isEqualTo(67);
    }
}
