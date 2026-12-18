package com.example.memorizer.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerCheckerTest {

    private final AnswerChecker checker = new AnswerChecker();

    @Test
    void ignoresCaseSpacesAndEdgePunctuation() {
        assertThat(checker.matches("  ПАРИЖ. ", "париж")).isTrue();
        assertThat(checker.matches("«Париж»", "Париж")).isTrue();
        assertThat(checker.matches("новый   город", "Новый город")).isTrue();
    }

    @Test
    void treatsYoAndYeAsSame() {
        assertThat(checker.matches("ёжик", "ежик")).isTrue();
    }

    @Test
    void acceptsAnyOfAlternatives() {
        assertThat(checker.matches("colour", "color|colour")).isTrue();
        assertThat(checker.matches("color", "color|colour")).isTrue();
        assertThat(checker.matches("kolor", "color|colour")).isFalse();
    }

    @Test
    void allowsOneTypoInLongAnswers() {
        assertThat(checker.matches("photosynthesys", "photosynthesis")).isTrue();
        assertThat(checker.matches("photosinthesys", "photosynthesis")).isFalse();
    }

    @Test
    void doesNotAllowTyposInShortAnswers() {
        assertThat(checker.matches("cut", "cat")).isFalse();
        assertThat(checker.matches("парик", "париж")).isFalse();
    }

    @Test
    void rejectsWrongEmptyAndNullAnswers() {
        assertThat(checker.matches("Лондон", "Париж")).isFalse();
        assertThat(checker.matches("   ", "Париж")).isFalse();
        assertThat(checker.matches(null, "Париж")).isFalse();
        assertThat(checker.matches("Париж", null)).isFalse();
    }

    @Test
    void levenshteinDistance() {
        assertThat(AnswerChecker.levenshtein("kitten", "sitting")).isEqualTo(3);
        assertThat(AnswerChecker.levenshtein("abc", "abc")).isZero();
        assertThat(AnswerChecker.levenshtein("", "abc")).isEqualTo(3);
    }
}
