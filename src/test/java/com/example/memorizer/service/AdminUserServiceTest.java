package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.dto.AdminUserView;
import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminUserServiceTest {

    private static final Long ADMIN_ID = 1L;
    private static final Long USER_ID = 2L;
    private static final Long OTHER_ADMIN_ID = 3L;

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProfileRepository profileRepository;

    @InjectMocks
    private AdminUserService service;

    private User admin;
    private User user;
    private User otherAdmin;

    private User user(Long id, String name, Role role, boolean active) {
        User u = new User();
        u.setId(id);
        u.setUsername(name);
        u.setRole(role);
        u.setActive(active);
        return u;
    }

    @BeforeEach
    void setUp() {
        admin = user(ADMIN_ID, "admin", Role.ROLE_ADMIN, true);
        user = user(USER_ID, "anna", Role.ROLE_USER, true);
        otherAdmin = user(OTHER_ADMIN_ID, "boss", Role.ROLE_ADMIN, true);
        when(userRepository.findById(ADMIN_ID)).thenReturn(Optional.of(admin));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.findById(OTHER_ADMIN_ID)).thenReturn(Optional.of(otherAdmin));
        when(userRepository.countByRoleAndActive(Role.ROLE_ADMIN, true)).thenReturn(2L);
    }

    @Test
    void block_regularUser_deactivatesAccount() {
        service.setActive(USER_ID, false, ADMIN_ID);

        assertThat(user.isActive()).isFalse();
        verify(userRepository).save(user);
    }

    @Test
    void unblock_reactivatesAccount() {
        user.setActive(false);

        service.setActive(USER_ID, true, ADMIN_ID);

        assertThat(user.isActive()).isTrue();
    }

    @Test
    void block_self_isForbidden() {
        assertThatThrownBy(() -> service.setActive(ADMIN_ID, false, ADMIN_ID))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(admin.isActive()).isTrue();
        verify(userRepository, never()).save(any());
    }

    @Test
    void block_lastActiveAdmin_isForbidden() {
        when(userRepository.countByRoleAndActive(Role.ROLE_ADMIN, true)).thenReturn(1L);

        assertThatThrownBy(() -> service.setActive(OTHER_ADMIN_ID, false, USER_ID))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("последнего администратора");
    }

    @Test
    void block_anotherAdmin_isAllowedWhenSeveralRemain() {
        service.setActive(OTHER_ADMIN_ID, false, ADMIN_ID);

        assertThat(otherAdmin.isActive()).isFalse();
    }

    @Test
    void changeRole_promotesUserToAdmin() {
        service.changeRole(USER_ID, Role.ROLE_ADMIN, ADMIN_ID);

        assertThat(user.getRole()).isEqualTo(Role.ROLE_ADMIN);
        verify(userRepository).save(user);
    }

    @Test
    void changeRole_memorizertesAnotherAdmin() {
        service.changeRole(OTHER_ADMIN_ID, Role.ROLE_USER, ADMIN_ID);

        assertThat(otherAdmin.getRole()).isEqualTo(Role.ROLE_USER);
    }

    @Test
    void changeRole_ofSelf_isForbidden() {
        assertThatThrownBy(() -> service.changeRole(ADMIN_ID, Role.ROLE_USER, ADMIN_ID))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(admin.getRole()).isEqualTo(Role.ROLE_ADMIN);
    }

    @Test
    void changeRole_demotingLastActiveAdmin_isForbidden() {
        when(userRepository.countByRoleAndActive(Role.ROLE_ADMIN, true)).thenReturn(1L);

        assertThatThrownBy(() -> service.changeRole(OTHER_ADMIN_ID, Role.ROLE_USER, USER_ID))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void changeRole_toTheSameRole_doesNothing() {
        service.changeRole(USER_ID, Role.ROLE_USER, ADMIN_ID);

        verify(userRepository, never()).save(any());
    }

    @Test
    void unknownUser_throwsNotFound() {
        assertThatThrownBy(() -> service.setActive(99L, false, ADMIN_ID))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void users_areSortedByNameAndEnrichedWithProfile() {
        Profile profile = new Profile();
        profile.setUserId(USER_ID);
        profile.setEmail("anna@x.ru");
        profile.setXpPoints(50);
        when(userRepository.findAll()).thenReturn(List.of(user, admin));
        when(profileRepository.findAll()).thenReturn(List.of(profile));

        List<AdminUserView> views = service.users();

        assertThat(views).extracting(AdminUserView::getUsername).containsExactly("admin", "anna");
        assertThat(views.get(0).getEmail()).isEmpty();
        assertThat(views.get(0).isAdmin()).isTrue();
        assertThat(views.get(1).getEmail()).isEqualTo("anna@x.ru");
        assertThat(views.get(1).getXpPoints()).isEqualTo(50);
    }
}
