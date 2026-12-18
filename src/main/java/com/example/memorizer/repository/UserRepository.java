package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Репозиторий для работы с учётными записями пользователей.
 * Предоставляет методы поиска пользователей, проверки уникальности
 * имени пользователя и получения статистики по ролям.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Находит пользователя по имени учётной записи.
     *
     * @param username имя пользователя
     * @return Optional с найденным пользователем или пустой Optional,
     * если пользователь не найден
     */
    Optional<User> findByUsername(String username);

    /**
     * Проверяет, зарегистрирован ли пользователь с указанным именем.
     *
     * @param username имя пользователя
     * @return true, если пользователь с таким именем существует,
     * иначе false
     */
    boolean existsByUsername(String username);

    /**
     * Подсчитывает количество пользователей с указанной ролью
     * и заданным состоянием активности.
     *
     * @param role роль пользователя
     * @param active признак активности учётной записи
     * @return количество пользователей, соответствующих условиям
     */
    long countByRoleAndActive(Role role, boolean active);
}