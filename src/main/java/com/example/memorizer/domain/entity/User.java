package com.example.memorizer.domain.entity;

import com.example.memorizer.domain.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Сущность пользователя системы.
 * Содержит данные для аутентификации, роль и состояние учётной записи.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    /**
     * Уникальный идентификатор пользователя.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long id;

    /**
     * Имя пользователя для входа в систему.
     * Должно быть уникальным и не превышать 50 символов.
     */
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /**
     * Хеш пароля пользователя, сформированный с использованием BCrypt.
     * Хранится вместо исходного пароля.
     */
    @Column(nullable = false)
    private String password;

    /**
     * Роль пользователя, определяющая его права доступа.
     * По умолчанию назначается роль ROLE_USER.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.ROLE_USER;

    /**
     * Признак активности учётной записи.
     * Неактивный пользователь не может войти в систему.
     * По умолчанию учётная запись активна.
     */
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
