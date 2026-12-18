package com.example.memorizer.service;

import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.domain.enums.CardStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class Sm2CalculatorTest {

    private final Sm2Calculator calculator = new Sm2Calculator();

    @Test
    void firstSuccessfulAnswer_schedulesThirtyMinutesLater() {
        var result = calculator.calculate(0, 2.5, 5, List.of());
        assertThat(result.repetitions()).isEqualTo(1);
        assertThat(result.interval()).isEqualTo(Duration.ofMinutes(30));
        assertThat(result.easeFactor()).isCloseTo(2.6, within(0.0001));
    }

    @Test
    void secondAndThirdSuccessfulAnswers_followShortLearningSteps() {
        var second = calculator.calculate(1, 2.5, 5, List.of(5));
        var third = calculator.calculate(2, 2.6, 5, List.of(5, 5));
        assertThat(second.interval()).isEqualTo(Duration.ofDays(1));
        assertThat(third.interval()).isEqualTo(Duration.ofDays(3));
    }

    @Test
    void fourthAnswer_usesHistoryAndKeepsAdjustmentWithinFifteenPercent() {
        var remembered = calculator.calculate(3, 2.5, 5, List.of(5, 5, 5));
        var hard = calculator.calculate(3, 2.5, 3, List.of(3, 3, 3));
        assertThat(remembered.interval()).isEqualTo(Duration.ofMillis(Math.round(Duration.ofDays(7).toMillis() * 1.15)));
        assertThat(hard.interval()).isEqualTo(Duration.ofDays(7));
    }

    @Test
    void forgottenAnswer_resetsSeriesAndSchedulesThirtyMinutesLater() {
        var result = calculator.calculate(5, 2.2, 0, List.of(5, 5, 5, 5, 5));
        assertThat(result.repetitions()).isZero();
        assertThat(result.interval()).isEqualTo(Duration.ofMinutes(30));
        assertThat(result.easeFactor()).isCloseTo(2.2, within(0.0001));
    }

    @Test
    void weightedSuccess_givesMoreWeightToRecentAnswers() {
        double score = calculator.weightedSuccess(List.of(5, 5, 0));
        assertThat(score).isEqualTo(0.5); // (1*1 + 2*1 + 3*0) / 6
    }

    @Test
    void invalidQuality_throwsException() {
        assertThatThrownBy(() -> calculator.calculate(0, 2.5, 6, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> calculator.calculate(0, 2.5, -1, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void apply_setsExactNextReviewTime() {
        UserCardProgress progress = new UserCardProgress();
        Instant now = Instant.parse("2026-11-02T10:00:00Z");
        calculator.apply(progress, AnswerGrade.REMEMBERED, now, List.of());
        assertThat(progress.getNextReviewAt()).isEqualTo(now.plus(Duration.ofMinutes(30)));
        assertThat(progress.getIntervalDays()).isZero(); // точные 30 минут хранятся в nextReviewAt
        assertThat(progress.getStatus()).isEqualTo(CardStatus.LEARNING);
    }

    @Test
    void apply_marksCardAsReviewWhenActualIntervalIsAtLeastTwentyOneDays() {
        UserCardProgress progress = new UserCardProgress();
        progress.setRepetitions(6);
        Instant now = Instant.parse("2026-11-02T10:00:00Z");
        calculator.apply(progress, AnswerGrade.REMEMBERED, now, List.of(5, 5, 5, 5, 5));
        assertThat(progress.getStatus()).isEqualTo(CardStatus.REVIEW);
        assertThat(progress.getNextReviewAt()).isAfter(now.plus(Duration.ofDays(21)));
    }
}
