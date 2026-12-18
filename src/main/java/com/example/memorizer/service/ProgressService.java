package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.repository.UserCardProgressRepository;
import com.example.memorizer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Сервис для создания и управления записями прогресса изучения карточек.
 * Обеспечивает хранение индивидуального состояния каждой карточки
 * для каждого пользователя.
 */
@Service
@RequiredArgsConstructor
public class ProgressService {

    /** Репозиторий для работы с записями прогресса изучения карточек. */
    private final UserCardProgressRepository progressRepository;

    /** Репозиторий для получения пользователей. */
    private final UserRepository userRepository;

    /**
     * Создаёт запись прогресса для указанной карточки и пользователя,
     * если такая запись ещё не существует.
     * Новая запись создаётся со статусом NEW, установленным по умолчанию
     * в сущности {@link UserCardProgress}.
     *
     * @param userId идентификатор пользователя
     * @param card карточка, для которой необходимо создать запись прогресса
     */
    @Transactional
    public void ensureProgress(Long userId, Flashcard card) {
        if (progressRepository.existsByUserIdAndCardId(userId, card.getId())) {
            return;
        }
        UserCardProgress progress = new UserCardProgress();
        progress.setUser(userRepository.getReferenceById(userId));
        progress.setCard(card);
        progressRepository.save(progress);
    }
}