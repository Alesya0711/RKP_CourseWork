package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Achievement;
import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.UserAchievement;
import com.example.memorizer.domain.enums.ConditionType;
import com.example.memorizer.repository.AchievementRepository;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.UserAchievementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AchievementServiceTest {

    @Mock
    private AchievementRepository achievementRepository;
    @Mock
    private UserAchievementRepository userAchievementRepository;
    @Mock
    private SessionLogRepository sessionLogRepository;

    @InjectMocks
    private AchievementService service;

    private Achievement achievement(Long id, String title, ConditionType type, int threshold) {
        Achievement a = new Achievement();
        a.setId(id);
        a.setTitle(title);
        a.setConditionType(type);
        a.setThreshold(threshold);
        return a;
    }

    private Profile profile(int streak, int xp) {
        Profile p = new Profile();
        p.setCurrentStreak(streak);
        p.setXpPoints(xp);
        return p;
    }

    @Test
    void awardsAchievementsWhoseConditionIsMet() {
        when(achievementRepository.findAll()).thenReturn(List.of(
                achievement(1L, "Три дня", ConditionType.STREAK, 3),
                achievement(2L, "100 XP", ConditionType.XP, 100),
                achievement(3L, "50 карточек", ConditionType.CARDS_REVIEWED, 50)));
        when(userAchievementRepository.findByUserId(1L)).thenReturn(List.of());
        when(sessionLogRepository.countBySessionUserId(1L)).thenReturn(60L);

        List<String> result = service.awardEarned(1L, profile(3, 40));

        assertThat(result).containsExactlyInAnyOrder("Три дня", "50 карточек");
        verify(userAchievementRepository, org.mockito.Mockito.times(2)).save(any(UserAchievement.class));
    }

    @Test
    void doesNotAwardAchievementTwice() {
        when(achievementRepository.findAll()).thenReturn(List.of(
                achievement(1L, "Три дня", ConditionType.STREAK, 3)));
        when(userAchievementRepository.findByUserId(1L)).thenReturn(List.of(new UserAchievement(1L, 1L)));

        List<String> result = service.awardEarned(1L, profile(10, 0));

        assertThat(result).isEmpty();
        verify(userAchievementRepository, never()).save(any());
    }

    @Test
    void doesNotAwardWhenThresholdNotReached() {
        when(achievementRepository.findAll()).thenReturn(List.of(
                achievement(2L, "100 XP", ConditionType.XP, 100)));
        when(userAchievementRepository.findByUserId(1L)).thenReturn(List.of());

        assertThat(service.awardEarned(1L, profile(1, 99))).isEmpty();
        verify(userAchievementRepository, never()).save(any());
    }
}
