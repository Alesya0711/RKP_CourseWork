package com.example.memorizer.service;

import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.domain.enums.CardStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Компонент адаптивного алгоритма интервального повторения карточек.
 * Рассчитывает интервалы между повторениями с учётом качества ответов
 * пользователя, количества повторений и истории предыдущих оценок.
 */
@Component
public class Sm2Calculator {

    /** Минимально допустимое значение коэффициента лёгкости запоминания. */
    public static final double MIN_EASE_FACTOR = 1.3;

    /** Количество дней, после которого карточка переводится в статус REVIEW. */
    public static final int REVIEW_THRESHOLD_DAYS = 21;

    /** Максимальное количество последних оценок, учитываемых алгоритмом. */
    public static final int HISTORY_SIZE = 5;

    /** Минимальный множитель базового интервала с учётом истории ответов. */
    public static final double MIN_HISTORY_FACTOR = 0.85;

    /** Максимальный множитель базового интервала с учётом истории ответов. */
    public static final double MAX_HISTORY_FACTOR = 1.15;

    /**
     * Базовые интервалы между успешными повторениями.
     * Значение выбирается в зависимости от порядкового номера повторения.
     */
    private static final Duration[] BASE_INTERVALS = {
            Duration.ofMinutes(30),
            Duration.ofDays(1),
            Duration.ofDays(3),
            Duration.ofDays(7),
            Duration.ofDays(14),
            Duration.ofDays(21),
            Duration.ofDays(30)
    };

    /**
     * Результат расчёта алгоритма, содержащий обновлённые параметры прогресса.
     *
     * @param repetitions количество выполненных успешных повторений
     * @param intervalDays интервал повторения в полных днях
     * @param easeFactor коэффициент лёгкости запоминания
     * @param interval точная продолжительность интервала до следующего повторения
     */
    public record Result(int repetitions, int intervalDays, double easeFactor, Duration interval) { }

    /**
     * Рассчитывает новое состояние карточки после ответа пользователя.
     * История оценок передаётся от более ранних ответов к более поздним.
     * Текущая оценка добавляется в конец истории и учитывается при адаптации
     * интервала повторения.
     *
     * При оценке ниже 3 карточка возвращается к начальному этапу обучения.
     * При успешном ответе увеличивается количество повторений,
     * рассчитывается интервал и обновляется коэффициент лёгкости.
     *
     * @param repetitions текущее количество успешных повторений
     * @param easeFactor текущий коэффициент лёгкости запоминания
     * @param quality оценка качества ответа от 0 до 5
     * @param previousGrades история предыдущих оценок пользователя
     * @return результат расчёта нового состояния карточки
     * @throws IllegalArgumentException если оценка качества находится вне диапазона от 0 до 5
     */
    public Result calculate(int repetitions, double easeFactor, int quality, List<Integer> previousGrades) {
        if (quality < 0 || quality > 5) {
            throw new IllegalArgumentException("Оценка качества должна быть от 0 до 5, получено: " + quality);
        }
        if (previousGrades == null) previousGrades = List.of();

        if (quality < 3) {
            return new Result(0, 0, easeFactor, Duration.ofMinutes(30));
        }

        int newRepetitions = repetitions + 1;
        Duration baseInterval = baseInterval(newRepetitions);
        Duration interval = baseInterval;

        // Первые три шага обучения остаются фиксированными. Далее учитывается история ответов.
        if (newRepetitions >= 4) {
            List<Integer> grades = new ArrayList<>(previousGrades);
            grades.add(quality);
            if (grades.size() > HISTORY_SIZE) {
                grades = new ArrayList<>(grades.subList(grades.size() - HISTORY_SIZE, grades.size()));
            }
            double historyScore = weightedSuccess(grades);
            double factor = MIN_HISTORY_FACTOR + (MAX_HISTORY_FACTOR - MIN_HISTORY_FACTOR) * historyScore;
            long adjustedMillis = Math.round(baseInterval.toMillis() * factor);
            interval = Duration.ofMillis(adjustedMillis);
        }

        double d = 5 - quality;
        double newEase = easeFactor + (0.1 - d * (0.08 + d * 0.02));
        newEase = Math.max(MIN_EASE_FACTOR, newEase);

        // В целочисленном поле сохраняется полное число дней; точный срок хранится в nextReviewAt.
        int intervalDays = (int) interval.toDays();
        return new Result(newRepetitions, intervalDays, newEase, interval);
    }

    /**
     * Рассчитывает взвешенную успешность ответов пользователя.
     * Более поздние оценки имеют больший вес при определении итогового
     * показателя успешности. Учитываются не более последних HISTORY_SIZE оценок.
     *
     * @param grades список оценок пользователя
     * @return показатель успешности в диапазоне от 0 до 1;
     *         при отсутствии оценок возвращается значение 0.5
     */
    public double weightedSuccess(List<Integer> grades) {
        if (grades == null || grades.isEmpty()) return 0.5;
        int from = Math.max(0, grades.size() - HISTORY_SIZE);
        List<Integer> recent = grades.subList(from, grades.size());
        double weightedSum = 0;
        double weightsSum = 0;
        int weight = 1;
        for (Integer grade : recent) {
            double value = grade == null ? 0 : grade >= 5 ? 1.0 : grade >= 3 ? 0.5 : 0.0;
            weightedSum += weight * value;
            weightsSum += weight;
            weight++;
        }
        return weightsSum == 0 ? 0.5 : weightedSum / weightsSum;
    }

    /**
     * Возвращает базовый интервал повторения для указанного номера повторения.
     * Если номер превышает количество заданных интервалов, используется
     * последний интервал из массива.
     *
     * @param repetitions порядковый номер повторения
     * @return базовая продолжительность интервала
     */
    private Duration baseInterval(int repetitions) {
        int index = Math.min(Math.max(repetitions - 1, 0), BASE_INTERVALS.length - 1);
        return BASE_INTERVALS[index];
    }

    /**
     * Применяет результат оценки ответа к записи прогресса пользователя.
     * Обновляет количество повторений, интервал, коэффициент лёгкости,
     * время последнего ответа и дату следующего повторения.
     * Также определяет статус карточки в зависимости от рассчитанного интервала.
     *
     * @param progress запись прогресса изучения карточки
     * @param grade оценка качества ответа пользователя
     * @param now момент времени, в который был дан ответ
     * @param previousGrades история предыдущих оценок пользователя
     */
    public void apply(UserCardProgress progress, AnswerGrade grade, Instant now, List<Integer> previousGrades) {
        Result r = calculate(progress.getRepetitions(), progress.getEaseFactor(), grade.getQuality(), previousGrades);
        progress.setRepetitions(r.repetitions());
        progress.setIntervalDays(r.intervalDays());
        progress.setEaseFactor(r.easeFactor());
        progress.setLastReviewedAt(now);
        progress.setNextReviewAt(now.plus(r.interval()));
        progress.setStatus(r.repetitions() > 0 && r.interval().compareTo(Duration.ofDays(REVIEW_THRESHOLD_DAYS)) >= 0
                ? CardStatus.REVIEW : CardStatus.LEARNING);
    }

    /**
     * Преобразует продолжительность интервала в краткое текстовое представление.
     * В зависимости от длительности возвращает значение в минутах, часах
     * или днях.
     *
     * @param interval продолжительность интервала
     * @return строковое представление интервала для отображения пользователю
     */
    public String describe(Duration interval) {
        if (interval.toMinutes() < 60) return interval.toMinutes() + " мин.";
        if (interval.toHours() < 24) return interval.toHours() + " ч.";
        long days = interval.toDays();
        if (interval.minusDays(days).isZero()) return days + " дн.";
        return String.format(java.util.Locale.ROOT, "%.1f дн.", interval.toMillis() / 86_400_000.0);
    }
}