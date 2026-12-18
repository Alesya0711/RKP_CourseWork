package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.dto.RegistrationForm;
import com.example.memorizer.exception.RegistrationException;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private RegistrationForm form(String username, String email) {
        RegistrationForm f = new RegistrationForm();
        f.setUsername(username);
        f.setEmail(email);
        f.setPassword("secret1");
        f.setConfirmPassword("secret1");
        return f;
    }

    @Test
    void register_createsUserWithEncodedPasswordAndProfile() {
        when(userRepository.existsByUsername("anna")).thenReturn(false);
        when(profileRepository.existsByEmail("anna@mail.ru")).thenReturn(false);
        when(passwordEncoder.encode("secret1")).thenReturn("HASH");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = userService.register(form("  anna ", "Anna@Mail.ru"));

        assertThat(created.getUsername()).isEqualTo("anna");
        assertThat(created.getPassword()).isEqualTo("HASH");
        assertThat(created.getRole()).isEqualTo(Role.ROLE_USER);
        assertThat(created.isActive()).isTrue();

        ArgumentCaptor<Profile> captor = ArgumentCaptor.forClass(Profile.class);
        verify(profileRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("anna@mail.ru");
        assertThat(captor.getValue().getUser()).isSameAs(created);
    }

    @Test
    void register_withExistingUsername_throwsAndSavesNothing() {
        when(userRepository.existsByUsername("anna")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(form("anna", "anna@mail.ru")))
                .isInstanceOf(RegistrationException.class)
                .extracting("field").isEqualTo("username");

        verify(userRepository, never()).save(any());
        verify(profileRepository, never()).save(any());
    }

    @Test
    void register_withExistingEmail_throwsAndSavesNothing() {
        when(userRepository.existsByUsername("anna")).thenReturn(false);
        when(profileRepository.existsByEmail("anna@mail.ru")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(form("anna", "anna@mail.ru")))
                .isInstanceOf(RegistrationException.class)
                .extracting("field").isEqualTo("email");

        verify(userRepository, never()).save(any());
    }
}
