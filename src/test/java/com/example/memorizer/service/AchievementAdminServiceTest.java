package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Achievement;
import com.example.memorizer.domain.enums.ConditionType;
import com.example.memorizer.dto.AchievementAdminView;
import com.example.memorizer.dto.AchievementForm;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.AchievementRepository;
import com.example.memorizer.repository.UserAchievementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AchievementAdminServiceTest {

    @Mock
    private AchievementRepository achievementRepository;
    @Mock
    private UserAchievementRepository userAchievementRepository;

    @InjectMocks
    private AchievementAdminService service;

    private AchievementForm form() {
        AchievementForm f = new AchievementForm();
        f.setTitle("  Месяц без пропусков ");
        f.setDescription("   ");
        f.setIconUrl("");
        f.setConditionType(ConditionType.STREAK);
        f.setThreshold(30);
        return f;
    }

    private Achievement achievement(Long id, String title) {
        Achievement a = new Achievement();
        a.setId(id);
        a.setTitle(title);
        a.setConditionType(ConditionType.XP);
        a.setThreshold(100);
        return a;
    }

    @Test
    void create_trimsTextAndConvertsBlankFieldsToNull() {
        service.create(form());

        ArgumentCaptor<Achievement> captor = ArgumentCaptor.forClass(Achievement.class);
        verify(achievementRepository).save(captor.capture());
        Achievement saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("Месяц без пропусков");
        assertThat(saved.getDescription()).isNull();
        assertThat(saved.getIconUrl()).isNull();
        assertThat(saved.getConditionType()).isEqualTo(ConditionType.STREAK);
        assertThat(saved.getThreshold()).isEqualTo(30);
    }

    @Test
    void update_changesExistingAchievement() {
        Achievement existing = achievement(7L, "Старое");
        when(achievementRepository.findById(7L)).thenReturn(Optional.of(existing));

        service.update(7L, form());

        assertThat(existing.getTitle()).isEqualTo("Месяц без пропусков");
        assertThat(existing.getThreshold()).isEqualTo(30);
        verify(achievementRepository).save(existing);
    }

    @Test
    void delete_removesAchievement() {
        Achievement existing = achievement(7L, "Старое");
        when(achievementRepository.findById(7L)).thenReturn(Optional.of(existing));

        service.delete(7L);

        verify(achievementRepository).delete(existing);
    }

    @Test
    void unknownAchievement_throwsNotFound() {
        when(achievementRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getForEdit(99L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void list_showsHowManyUsersEarnedEachAchievement() {
        when(achievementRepository.findAll()).thenReturn(List.of(achievement(2L, "Б"), achievement(1L, "А")));
        when(userAchievementRepository.countByAchievementId(1L)).thenReturn(4L);
        when(userAchievementRepository.countByAchievementId(2L)).thenReturn(0L);

        List<AchievementAdminView> views = service.list();

        assertThat(views).extracting(AchievementAdminView::getTitle).containsExactly("А", "Б");
        assertThat(views.get(0).getEarnedCount()).isEqualTo(4);
    }
}
