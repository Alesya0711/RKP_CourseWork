package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Achievement;
import com.example.memorizer.dto.AchievementAdminView;
import com.example.memorizer.dto.AchievementForm;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.AchievementRepository;
import com.example.memorizer.repository.UserAchievementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * Сервис административного управления справочником достижений.
 *
 * Обеспечивает получение списка достижений, подготовку данных
 * для редактирования, создание, изменение и удаление записей.
 * Условия получения достижений задаются их типом и пороговым значением.
 *
 * При изменении справочника очищает соответствующий кэш.
 */
@Service
@RequiredArgsConstructor
public class AchievementAdminService {

    /**
     * Репозиторий для выполнения операций с достижениями.
     */
    private final AchievementRepository achievementRepository;

    /**
     * Репозиторий для получения сведений о достижениях пользователей.
     */
    private final UserAchievementRepository userAchievementRepository;

    /**
     * Возвращает список достижений для административного интерфейса.
     *
     * Результат сортируется по идентификатору. Для каждого достижения
     * дополнительно определяется количество пользователей,
     * которые его получили.
     *
     * @return отсортированный список представлений достижений
     */
    @Transactional(readOnly = true)
    public List<AchievementAdminView> list() {
        return achievementRepository.findAll().stream()
                .sorted(Comparator.comparing(Achievement::getId))
                .map(a -> new AchievementAdminView(a.getId(), a.getTitle(), a.getDescription(), a.getIconUrl(),
                        a.getConditionType(), a.getThreshold(),
                        userAchievementRepository.countByAchievementId(a.getId())))
                .toList();
    }

    /**
     * Подготавливает форму с текущими данными достижения
     * для последующего редактирования.
     *
     * @param id идентификатор достижения
     * @return заполненная форма редактирования
     * @throws ResourceNotFoundException если достижение не найдено
     */
    @Transactional(readOnly = true)
    public AchievementForm getForEdit(Long id) {
        Achievement a = require(id);
        AchievementForm form = new AchievementForm();
        form.setTitle(a.getTitle());
        form.setDescription(a.getDescription());
        form.setIconUrl(a.getIconUrl());
        form.setConditionType(a.getConditionType());
        form.setThreshold(a.getThreshold());
        return form;
    }

    /**
     * Создаёт новое достижение на основе переданной формы.
     *
     * После сохранения очищает кэш справочника достижений.
     *
     * @param form форма с данными нового достижения
     */
    @CacheEvict(value = "achievements", allEntries = true)
    @Transactional
    public void create(AchievementForm form) {
        Achievement a = new Achievement();
        apply(a, form);
        achievementRepository.save(a);
    }

    /**
     * Обновляет существующее достижение.
     *
     * После изменения очищает кэш справочника достижений.
     *
     * @param id идентификатор изменяемого достижения
     * @param form форма с обновлёнными данными
     * @throws ResourceNotFoundException если достижение не найдено
     */
    @CacheEvict(value = "achievements", allEntries = true)
    @Transactional
    public void update(Long id, AchievementForm form) {
        Achievement a = require(id);
        apply(a, form);
        achievementRepository.save(a);
    }

    /**
     * Удаляет достижение по идентификатору.
     *
     * Перед удалением проверяет наличие записи.
     * После удаления очищает кэш справочника достижений.
     *
     * @param id идентификатор удаляемого достижения
     * @throws ResourceNotFoundException если достижение не найдено
     */
    @CacheEvict(value = "achievements", allEntries = true)
    @Transactional
    public void delete(Long id) {
        achievementRepository.delete(require(id));
    }

    /**
     * Переносит данные из формы в сущность достижения.
     *
     * Название обрезается от пробелов по краям.
     * Пустые описания и ссылки на иконки преобразуются в null.
     *
     * @param a сущность достижения для заполнения
     * @param form форма с исходными данными
     */
    private void apply(Achievement a, AchievementForm form) {
        a.setTitle(form.getTitle().trim());
        a.setDescription(blankToNull(form.getDescription()));
        a.setIconUrl(blankToNull(form.getIconUrl()));
        a.setConditionType(form.getConditionType());
        a.setThreshold(form.getThreshold());
    }

    /**
     * Преобразует пустую или состоящую из пробелов строку в null.
     *
     * Непустая строка возвращается после удаления пробелов
     * в начале и конце.
     *
     * @param value исходная строка
     * @return очищенная строка или null
     */
    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    /**
     * Находит достижение по идентификатору.
     *
     * @param id идентификатор достижения
     * @return найденная сущность достижения
     * @throws ResourceNotFoundException если достижение не найдено
     */
    private Achievement require(Long id) {
        return achievementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Достижение не найдено"));
    }
}