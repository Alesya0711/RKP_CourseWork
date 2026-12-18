package com.example.memorizer.repository;

import com.example.memorizer.domain.entity.CardType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Репозиторий для работы с типами учебных карточек.
 * Предоставляет стандартные операции сохранения, поиска,
 * обновления и удаления записей сущности CardType.
 */
public interface CardTypeRepository extends JpaRepository<CardType, Long> {

    /**
     * Находит тип карточки по его названию.
     *
     * @param name название типа карточки
     * @return Optional с найденным типом карточки или пустое значение,
     * если запись не найдена
     */
    Optional<CardType> findByName(String name);

    /**
     * Проверяет существование типа карточки с указанным названием
     * без учёта регистра символов.
     *
     * @param name название типа карточки
     * @return true, если тип карточки существует, иначе false
     */
    boolean existsByNameIgnoreCase(String name);
}
