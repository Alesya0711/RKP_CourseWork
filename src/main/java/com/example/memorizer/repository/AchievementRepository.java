package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.Achievement;
import com.example.memorizer.domain.enums.ConditionType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
/**
 * Репозиторий для работы с достижениями пользователей.
 * Предоставляет стандартные операции сохранения, поиска,
 * обновления и удаления записей сущности Achievement.
 */
public interface AchievementRepository extends JpaRepository<Achievement, Long> {

    /**
     * Находит все достижения с указанным типом условия получения.
     *
     * @param conditionType тип условия получения достижения
     * @return список достижений с указанным типом условия
     */
    List<Achievement> findByConditionType(ConditionType conditionType);
}
