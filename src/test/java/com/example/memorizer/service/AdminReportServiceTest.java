package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.dto.ActivityRow;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.StudySessionRepository;
import com.example.memorizer.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminReportServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private StudySessionRepository sessionRepository;
    @Mock
    private SessionLogRepository logRepository;

    @InjectMocks
    private AdminReportService service;

    private User user(Long id, String name, Role role, boolean active) {
        User u = new User();
        u.setId(id);
        u.setUsername(name);
        u.setRole(role);
        u.setActive(active);
        return u;
    }

    private Profile profile(Long userId, String email, int xp, int streak, LocalDate last) {
        Profile p = new Profile();
        p.setUserId(userId);
        p.setEmail(email);
        p.setXpPoints(xp);
        p.setCurrentStreak(streak);
        p.setLastActivityDate(last);
        return p;
    }

    @Test
    void activity_combinesUsersProfilesAndStatsSortedByReviews() {
        when(userRepository.findAll()).thenReturn(List.of(
                user(1L, "admin", Role.ROLE_ADMIN, true),
                user(2L, "anna", Role.ROLE_USER, true),
                user(3L, "boris", Role.ROLE_USER, false)));
        when(profileRepository.findAll()).thenReturn(List.of(
                profile(1L, "admin@x.ru", 0, 0, null),
                profile(2L, "anna@x.ru", 120, 4, LocalDate.of(2026, 11, 2))));
        when(sessionRepository.countFinishedByUser(any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{2L, 3L}));
        when(logRepository.reviewStatsByUser(any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{2L, 10L, 7L}));

        List<ActivityRow> rows = service.activity(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2));

        assertThat(rows).extracting(ActivityRow::getUsername).containsExactly("anna", "admin", "boris");

        ActivityRow anna = rows.get(0);
        assertThat(anna.getSessions()).isEqualTo(3);
        assertThat(anna.getReviews()).isEqualTo(10);
        assertThat(anna.getCorrect()).isEqualTo(7);
        assertThat(anna.getAccuracy()).isEqualTo(70);
        assertThat(anna.getXpPoints()).isEqualTo(120);
        assertThat(anna.getEmail()).isEqualTo("anna@x.ru");

        ActivityRow boris = rows.get(2);
        assertThat(boris.isActive()).isFalse();
        assertThat(boris.getEmail()).isEmpty();      // профиля нет
        assertThat(boris.getReviews()).isZero();
    }

    @Test
    void activity_handlesNullSumFromDatabase() {
        when(userRepository.findAll()).thenReturn(List.of(user(2L, "anna", Role.ROLE_USER, true)));
        when(profileRepository.findAll()).thenReturn(List.of());
        when(sessionRepository.countFinishedByUser(any(), any())).thenReturn(List.of());
        when(logRepository.reviewStatsByUser(any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{2L, 4L, null}));

        List<ActivityRow> rows = service.activity(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2));

        assertThat(rows.get(0).getCorrect()).isZero();
        assertThat(rows.get(0).getAccuracy()).isZero();
    }
}
