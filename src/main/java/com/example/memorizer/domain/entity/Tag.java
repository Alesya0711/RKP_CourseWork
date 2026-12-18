package com.example.memorizer.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Личный тег пользователя для группировки и классификации учебных карточек.
 * Название тега должно быть уникальным в пределах одного пользователя.
 */
@Entity
@Table(name = "tags", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "name"}))
@Getter
@Setter
@NoArgsConstructor
public class Tag {

    /**
     * Уникальный идентификатор тега.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tag_id")
    private Long id;

    /**
     * Пользователь, которому принадлежит тег.
     * Связь Many-to-One с сущностью User.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /**
     * Название тега.
     * Не может быть пустым и ограничено 20 символами.
     */
    @Column(nullable = false, length = 20)
    private String name;
}
