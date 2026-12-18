package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Репозиторий для работы с тегами учебных карточек.
 * Предоставляет методы поиска тегов, связанных с пользователями.
 */
public interface TagRepository extends JpaRepository<Tag, Long> {

    /**
     * Находит все теги, созданные указанным пользователем.
     *
     * @param userId идентификатор пользователя
     * @return список тегов пользователя
     */
    List<Tag> findByUserId(Long userId);

    /**
     * Находит тег указанного пользователя по его названию.
     *
     * @param userId идентификатор пользователя
     * @param name название тега
     * @return Optional с найденным тегом или пустой Optional,
     * если тег не найден
     */
    Optional<Tag> findByUserIdAndName(Long userId, String name);
}