package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.dto.AdminUserView;
import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Сервис административного управления учётными записями пользователей.
 *
 * Обеспечивает получение списка пользователей, блокировку и разблокировку
 * учётных записей, а также изменение пользовательских ролей.
 * Содержит проверки бизнес-правил, предотвращающие блокировку
 * самого администратора и потерю прав последним активным администратором.
 */
@Service
@RequiredArgsConstructor
public class AdminUserService {

    /**
     * Репозиторий для получения и изменения учётных записей пользователей.
     */
    private final UserRepository userRepository;

    /**
     * Репозиторий для получения профилей пользователей.
     */
    private final ProfileRepository profileRepository;

    /**
     * Возвращает список пользователей для административного интерфейса.
     *
     * Профили пользователей предварительно загружаются и сопоставляются
     * с учётными записями по идентификаторам. Результат сортируется
     * по имени пользователя без учёта регистра.
     *
     * @return список представлений пользователей с информацией
     * об учётных записях и профилях
     */
    @Transactional(readOnly = true)
    public List<AdminUserView> users() {
        Map<Long, Profile> profiles = profileRepository.findAll().stream()
                .collect(Collectors.toMap(Profile::getUserId, Function.identity()));
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getUsername, String.CASE_INSENSITIVE_ORDER))
                .map(user -> toView(user, profiles.get(user.getId())))
                .toList();
    }

    /**
     * Изменяет состояние активности учётной записи пользователя.
     *
     * При блокировке проверяется, что администратор не пытается
     * заблокировать собственную учётную запись или последнего
     * активного администратора.
     *
     * @param targetId идентификатор пользователя, состояние которого изменяется
     * @param active новое состояние активности учётной записи
     * @param actingAdminId идентификатор администратора,
     *                      выполняющего операцию
     * @throws ResourceNotFoundException если целевой пользователь не найден
     * @throws BusinessRuleException если операция нарушает бизнес-правила
     */
    @Transactional
    public void setActive(Long targetId, boolean active, Long actingAdminId) {
        User target = requireUser(targetId);
        if (!active) {
            if (target.getId().equals(actingAdminId)) {
                throw new BusinessRuleException("Нельзя заблокировать самого себя");
            }
            if (target.getRole() == Role.ROLE_ADMIN && target.isActive() && isLastActiveAdmin()) {
                throw new BusinessRuleException("Нельзя заблокировать последнего администратора");
            }
        }
        target.setActive(active);
        userRepository.save(target);
    }

    /**
     * Изменяет роль указанного пользователя.
     *
     * Проверяет, что администратор не изменяет собственную роль
     * и что операция не приведёт к потере прав последним
     * активным администратором.
     *
     * Если пользователь уже имеет указанную роль, изменение не выполняется.
     *
     * @param targetId идентификатор пользователя, роль которого изменяется
     * @param newRole новая роль пользователя
     * @param actingAdminId идентификатор администратора,
     *                      выполняющего операцию
     * @throws ResourceNotFoundException если целевой пользователь не найден
     * @throws BusinessRuleException если операция нарушает бизнес-правила
     */
    @Transactional
    public void changeRole(Long targetId, Role newRole, Long actingAdminId) {
        User target = requireUser(targetId);
        if (target.getRole() == newRole) {
            return;
        }
        if (target.getId().equals(actingAdminId)) {
            throw new BusinessRuleException("Нельзя изменить собственную роль");
        }
        if (target.getRole() == Role.ROLE_ADMIN && target.isActive() && isLastActiveAdmin()) {
            throw new BusinessRuleException("Нельзя лишить прав последнего администратора");
        }
        target.setRole(newRole);
        userRepository.save(target);
    }

    /**
     * Проверяет, является ли указанный администратор последним
     * активным администратором системы.
     *
     * @return true, если активный администратор только один или отсутствует,
     * иначе false
     */
    private boolean isLastActiveAdmin() {
        return userRepository.countByRoleAndActive(Role.ROLE_ADMIN, true) <= 1;
    }

    /**
     * Находит пользователя по идентификатору.
     *
     * @param id идентификатор пользователя
     * @return найденная учётная запись пользователя
     * @throws ResourceNotFoundException если пользователь не найден
     */
    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
    }

    /**
     * Преобразует учётную запись и профиль пользователя
     * в объект представления для административного интерфейса.
     *
     * Если профиль отсутствует, для его показателей используются
     * значения по умолчанию.
     *
     * @param user учётная запись пользователя
     * @param profile профиль пользователя или null, если он отсутствует
     * @return объект представления пользователя для администратора
     */
    private AdminUserView toView(User user, Profile profile) {
        return new AdminUserView(user.getId(), user.getUsername(),
                profile == null ? "" : profile.getEmail(),
                user.getRole().name(), user.getRole() == Role.ROLE_ADMIN, user.isActive(),
                profile == null ? 0 : profile.getXpPoints(),
                profile == null ? 0 : profile.getCurrentStreak(),
                profile == null ? null : profile.getLastActivityDate());
    }
}