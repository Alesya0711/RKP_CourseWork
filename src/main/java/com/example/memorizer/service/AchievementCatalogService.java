package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Achievement;
import com.example.memorizer.repository.AchievementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Сервис для получения справочника достижений.
 *
 * Обеспечивает получение списка всех доступных достижений.
 * Результат запроса кэшируется, чтобы уменьшить количество
 * обращений к базе данных при повторных вызовах.
 */
@Service
@RequiredArgsConstructor
public class AchievementCatalogService {

    /**
     * Репозиторий для получения данных о достижениях.
     */
    private final AchievementRepository achievementRepository;

    /**
     * Возвращает полный список достижений.
     *
     * Результат сохраняется в кэше с именем achievements.
     * При повторном вызове метода данные извлекаются из кэша,
     * если соответствующая запись в нём уже существует.
     *
     * @return список всех достижений
     */
    @Transactional(readOnly = true)
    @Cacheable("achievements")
    public List<Achievement> findAll() {
        return achievementRepository.findAll();
    }
}