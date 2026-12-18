package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.dto.ActivityRow;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.StudySessionRepository;
import com.example.memorizer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Сервис формирования административных отчётов об активности пользователей.
 *
 * Собирает сведения о завершённых сессиях, просмотренных карточках,
 * правильных ответах, профилях и показателях пользователей
 * за указанный период.
 */
@Service
@RequiredArgsConstructor
public class AdminReportService {

    /**
     * Репозиторий для получения учётных записей пользователей.
     */
    private final UserRepository userRepository;

    /**
     * Репозиторий для получения профилей пользователей.
     */
    private final ProfileRepository profileRepository;

    /**
     * Репозиторий для получения статистики завершённых сессий.
     */
    private final StudySessionRepository sessionRepository;

    /**
     * Репозиторий для получения статистики ответов на карточки.
     */
    private final SessionLogRepository logRepository;

    /**
     * Формирует отчёт об активности пользователей за указанный период.
     *
     * Границы периода преобразуются в моменты времени UTC.
     * Дата начала включается в период, дата окончания также включается
     * за счёт добавления одного дня к верхней границе.
     *
     * Данные о сессиях, ответах и профилях объединяются по идентификаторам
     * пользователей. Итоговый список сортируется по количеству просмотренных
     * карточек в порядке убывания, а затем по имени пользователя.
     *
     * @param from начальная дата отчётного периода
     * @param to конечная дата отчётного периода включительно
     * @return список строк отчёта об активности пользователей
     */
    @Transactional(readOnly = true)
    public List<ActivityRow> activity(LocalDate from, LocalDate to) {
        Instant fromInstant = from.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toInstant = to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        Map<Long, Long> sessions = new HashMap<>();
        for (Object[] row : sessionRepository.countFinishedByUser(fromInstant, toInstant)) {
            sessions.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        Map<Long, long[]> reviews = new HashMap<>();
        for (Object[] row : logRepository.reviewStatsByUser(fromInstant, toInstant)) {
            long total = ((Number) row[1]).longValue();
            long correct = row[2] == null ? 0 : ((Number) row[2]).longValue();
            reviews.put(((Number) row[0]).longValue(), new long[]{total, correct});
        }
        Map<Long, Profile> profiles = new HashMap<>();
        for (Profile profile : profileRepository.findAll()) {
            profiles.put(profile.getUserId(), profile);
        }

        return userRepository.findAll().stream()
                .map(user -> toRow(user, profiles.get(user.getId()), sessions, reviews))
                .sorted(Comparator.comparingLong(ActivityRow::getReviews).reversed()
                        .thenComparing(ActivityRow::getUsername))
                .toList();
    }

    /**
     * Преобразует данные пользователя и связанные с ним показатели
     * в строку административного отчёта.
     *
     * Если профиль или статистика пользователя отсутствуют,
     * для соответствующих показателей используются значения
     * по умолчанию.
     *
     * @param user учётная запись пользователя
     * @param profile профиль пользователя или null, если он отсутствует
     * @param sessions количество завершённых сессий по пользователям
     * @param reviews статистика ответов: общее количество и количество
     *                правильных ответов
     * @return строка отчёта с данными об активности пользователя
     */
    private ActivityRow toRow(
            User user,
            Profile profile,
            Map<Long, Long> sessions,
            Map<Long, long[]> reviews
    ) {
        long[] counters = reviews.getOrDefault(user.getId(), new long[2]);
        return new ActivityRow(user.getUsername(),
                profile == null ? "" : profile.getEmail(),
                user.getRole().name(), user.isActive(),
                sessions.getOrDefault(user.getId(), 0L),
                counters[0], counters[1], StatsService.percent(counters[1], counters[0]),
                profile == null ? 0 : profile.getXpPoints(),
                profile == null ? 0 : profile.getCurrentStreak(),
                profile == null ? null : profile.getLastActivityDate());
    }
}