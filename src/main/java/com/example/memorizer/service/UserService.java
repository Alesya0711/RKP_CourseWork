package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.dto.RegistrationForm;
import com.example.memorizer.exception.RegistrationException;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Сервис управления учётными записями пользователей.
 * <p>
 * Отвечает за регистрацию пользователей, создание связанных с ними профилей
 * и изменение паролей. При регистрации данные пользователя и его профиль
 * сохраняются в рамках одной транзакции.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    /** Репозиторий для создания и поиска учётных записей пользователей. */
    private final UserRepository userRepository;

    /** Репозиторий для создания и проверки профилей пользователей. */
    private final ProfileRepository profileRepository;

    /** Компонент для хеширования паролей перед сохранением в базе данных. */
    private final PasswordEncoder passwordEncoder;

    /**
     * Регистрирует нового пользователя с обычной ролью ROLE_USER.
     * <p>
     * Данные для регистрации извлекаются из формы. Создание пользователя
     * и связанного профиля выполняется в рамках одной транзакции.
     *
     * @param form заполненная форма регистрации с логином, электронной почтой и паролем
     * @return созданная учётная запись пользователя
     * @throws RegistrationException если логин или электронная почта уже заняты
     */
    @Transactional
    public User register(RegistrationForm form) {
        return create(form.getUsername(), form.getEmail(), form.getPassword(), Role.ROLE_USER);
    }

    /**
     * Создаёт пользователя с указанной ролью и связанный с ним профиль.
     * <p>
     * Перед сохранением логин и адрес электронной почты нормализуются:
     * у значений удаляются пробелы по краям, адрес электронной почты
     * приводится к нижнему регистру. Пароль сохраняется в виде хеша,
     * полученного с помощью {@link PasswordEncoder}.
     *
     * @param username логин нового пользователя
     * @param email адрес электронной почты пользователя
     * @param rawPassword исходный пароль до хеширования
     * @param role роль, назначаемая пользователю
     * @return созданная учётная запись пользователя
     * @throws RegistrationException если указанный логин или адрес электронной почты уже зарегистрирован
     */
    @Transactional
    public User create(String username, String email, String rawPassword, Role role) {
        String normalizedUsername = username.trim();
        String normalizedEmail = email.trim().toLowerCase();

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new RegistrationException("username", "Такой логин уже занят");
        }
        if (profileRepository.existsByEmail(normalizedEmail)) {
            throw new RegistrationException("email", "Эта почта уже зарегистрирована");
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setActive(true);
        user = userRepository.save(user);

        Profile profile = new Profile();
        profile.setUser(user);
        profile.setEmail(normalizedEmail);
        profileRepository.save(profile);

        return user;
    }

    /**
     * Изменяет пароль существующего пользователя.
     * <p>
     * Новый пароль предварительно хешируется с помощью {@link PasswordEncoder},
     * после чего обновлённая учётная запись сохраняется в базе данных.
     *
     * @param userId идентификатор пользователя, пароль которого необходимо изменить
     * @param newRawPassword новый пароль в исходном виде
     * @throws ResourceNotFoundException если пользователь с указанным идентификатором не найден
     */
    @Transactional
    public void resetPassword(Long userId, String newRawPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));

        // Шифруем новый пароль и сохраняем
        user.setPassword(passwordEncoder.encode(newRawPassword));
        userRepository.save(user);
    }
}