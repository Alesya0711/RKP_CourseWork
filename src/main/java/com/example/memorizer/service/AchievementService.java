package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Achievement;
import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.UserAchievement;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.UserAchievementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Сервис автоматической выдачи достижений пользователям.
 *
 * Проверяет выполнение условий получения достижений на основе
 * текущей серии занятий, количества набранных очков опыта
 * и общего количества просмотренных карточек.
 * Тип условия и необходимый порог хранятся в записи достижения.
 */
@Service
@RequiredArgsConstructor
public class AchievementService {

    /**
     * Репозиторий для получения и сохранения достижений пользователей.
     */
    private final UserAchievementRepository userAchievementRepository;

    /**
     * Репозиторий для получения статистики по просмотренным карточкам.
     */
    private final SessionLogRepository sessionLogRepository;

    /**
     * Сервис для получения справочника доступных достижений.
     */
    private final AchievementCatalogService achievementCatalogService;

    /**
     * Проверяет ещё не полученные пользователем достижения
     * и выдаёт те, условия которых выполнены.
     *
     * Для каждого достижения определяется текущее значение
     * соответствующего показателя: серии занятий, очков опыта
     * или количества просмотренных карточек.
     * Если значение достигает установленного порога,
     * достижение сохраняется в базе данных.
     *
     * @param userId идентификатор пользователя
     * @param profile профиль пользователя с текущими показателями
     * @return список названий новых полученных достижений
     */
    @Transactional
    public List<String> awardEarned(Long userId, Profile profile) {
        Set<Long> owned = userAchievementRepository.findByUserId(userId).stream()
                .map(UserAchievement::getAchievementId)
                .collect(Collectors.toSet());
        long reviewed = sessionLogRepository.countBySessionUserId(userId);

        List<String> earnedTitles = new ArrayList<>();
        for (Achievement achievement : achievementCatalogService.findAll()) {
            if (owned.contains(achievement.getId())) {
                continue;
            }
            long value = switch (achievement.getConditionType()) {
                case STREAK -> profile.getCurrentStreak();
                case XP -> profile.getXpPoints();
                case CARDS_REVIEWED -> reviewed;
            };
            if (value >= achievement.getThreshold()) {
                userAchievementRepository.save(new UserAchievement(userId, achievement.getId()));
                earnedTitles.add(achievement.getTitle());
            }
        }
        return earnedTitles;
    }
}