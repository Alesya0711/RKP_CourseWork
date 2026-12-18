package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Achievement;
import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.UserAchievement;
import com.example.memorizer.dto.AchievementView;
import com.example.memorizer.dto.ProfileForm;
import com.example.memorizer.dto.ProfileView;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.AchievementRepository;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.UserAchievementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Сервис управления профилем пользователя.
 * Обеспечивает просмотр персональной статистики и достижений,
 * получение настроек профиля и изменение пользовательских параметров,
 * включая адрес электронной почты, дневной лимит новых карточек
 * и настройки напоминаний.
 */
@Service
@RequiredArgsConstructor
public class ProfileService {

    /** Время напоминания по умолчанию, используемое при отсутствии указанного времени. */
    private static final LocalTime DEFAULT_REMINDER_TIME = LocalTime.of(9, 0);

    /** Репозиторий для получения и сохранения профилей пользователей. */
    private final ProfileRepository profileRepository;

    /** Репозиторий для получения списка достижений. */
    private final AchievementRepository achievementRepository;

    /** Репозиторий для получения достижений, полученных пользователями. */
    private final UserAchievementRepository userAchievementRepository;

    /**
     * Формирует представление профиля пользователя.
     * Получает сведения о пользователе, его статистике и всех доступных достижениях,
     * определяя, какие из них уже получены.
     *
     * @param userId идентификатор пользователя
     * @return представление профиля со статистикой и достижениями
     * @throws ResourceNotFoundException если профиль не найден
     */
    @Transactional(readOnly = true)
    public ProfileView view(Long userId) {
        Profile profile = requireProfile(userId);
        Map<Long, Instant> earned = userAchievementRepository.findByUserId(userId).stream()
                .collect(Collectors.toMap(UserAchievement::getAchievementId, UserAchievement::getEarnedAt));

        List<AchievementView> achievements = achievementRepository.findAll().stream()
                .sorted(Comparator.comparing(Achievement::getId))
                .map(a -> new AchievementView(a.getTitle(), a.getDescription(),
                        earned.containsKey(a.getId()), earned.get(a.getId())))
                .toList();

        return new ProfileView(profile.getUser().getUsername(), profile.getEmail(),
                profile.getCurrentStreak(), profile.getLongestStreak(), profile.getXpPoints(), achievements);
    }

    /**
     * Подготавливает форму с текущими настройками профиля пользователя.
     *
     * @param userId идентификатор пользователя
     * @return форма с адресом электронной почты, дневным лимитом карточек
     *         и настройками напоминаний
     * @throws ResourceNotFoundException если профиль не найден
     */
    @Transactional(readOnly = true)
    public ProfileForm getForm(Long userId) {
        Profile profile = requireProfile(userId);
        ProfileForm form = new ProfileForm();
        form.setEmail(profile.getEmail());
        form.setDailyNewCards(profile.getDailyNewCards());
        form.setRemindersEnabled(profile.isRemindersEnabled());
        form.setReminderTime(profile.getReminderTime());
        return form;
    }

    /**
     * Обновляет настройки профиля пользователя.
     * Адрес электронной почты приводится к нижнему регистру.
     * Перед сохранением проверяется, не используется ли он другим пользователем.
     * Если напоминания включены, но время не задано, устанавливается
     * время по умолчанию.
     *
     * @param userId идентификатор пользователя
     * @param form форма с обновлёнными настройками профиля
     * @throws ResourceNotFoundException если профиль не найден
     * @throws FormFieldException если указанный адрес электронной почты
     *         уже используется другим пользователем
     */
    @Transactional
    public void update(Long userId, ProfileForm form) {
        Profile profile = requireProfile(userId);
        String email = form.getEmail().trim().toLowerCase();

        boolean taken = profileRepository.findByEmail(email)
                .filter(other -> !other.getUserId().equals(userId))
                .isPresent();
        if (taken) {
            throw new FormFieldException("email", "Эта почта уже используется");
        }

        profile.setEmail(email);
        profile.setDailyNewCards(form.getDailyNewCards());
        profile.setRemindersEnabled(form.isRemindersEnabled());
        LocalTime time = form.getReminderTime();
        profile.setReminderTime(form.isRemindersEnabled() && time == null ? DEFAULT_REMINDER_TIME : time);
        profileRepository.save(profile);
    }

    /**
     * Находит профиль пользователя по его идентификатору.
     *
     * @param userId идентификатор пользователя
     * @return найденная сущность профиля
     * @throws ResourceNotFoundException если профиль не найден
     */
    private Profile requireProfile(Long userId) {
        return profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Профиль не найден"));
    }
}