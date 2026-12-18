package com.example.memorizer.service;

import lombok.Getter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Хранит состояние текущей сессии интервального повторения.
 * <p>
 * Объект сохраняется в HTTP-сессии пользователя и содержит очередь карточек,
 * текущую позицию в очереди и накопленные результаты обучения.
 * Реализует {@link Serializable} для возможности сериализации состояния.
 */
@Getter
public class StudySessionState implements Serializable {

    /** Версия класса для механизма сериализации. */
    private static final long serialVersionUID = 1L;

    /** Идентификатор учебной сессии в базе данных. */
    private final Long sessionId;

    /** Список идентификаторов карточек, включённых в очередь повторения. */
    private final List<Long> cardIds;

    /** Индекс текущей карточки в очереди. */
    private int position;

    /** Количество карточек, на которые пользователь уже ответил. */
    private int answered;

    /** Количество карточек, на которые пользователь ответил правильно. */
    private int correct;

    /** Общее количество очков опыта, заработанных за текущую сессию. */
    private int xpEarned;

    /**
     * Создаёт состояние учебной сессии.
     * <p>
     * Копирует переданный список идентификаторов карточек, чтобы хранить
     * собственную очередь повторения.
     *
     * @param sessionId идентификатор учебной сессии
     * @param cardIds список идентификаторов карточек для повторения
     */
    public StudySessionState(Long sessionId, List<Long> cardIds) {
        this.sessionId = sessionId;
        this.cardIds = new ArrayList<>(cardIds);
    }

    /**
     * Возвращает идентификатор текущей карточки.
     *
     * @return идентификатор карточки или null, если очередь исчерпана
     */
    public Long currentCardId() {
        return isExhausted() ? null : cardIds.get(position);
    }

    /**
     * Проверяет, закончились ли карточки в очереди повторения.
     *
     * @return true, если все карточки обработаны или пропущены
     */
    public boolean isExhausted() {
        return position >= cardIds.size();
    }

    /**
     * Возвращает общее количество карточек в очереди сессии.
     *
     * @return количество карточек
     */
    public int size() {
        return cardIds.size();
    }

    /**
     * Регистрирует результат ответа пользователя на текущую карточку.
     * <p>
     * Увеличивает счётчик обработанных карточек, при правильном ответе
     * увеличивает счётчик правильных ответов, добавляет заработанные очки
     * опыта и перемещает позицию очереди к следующей карточке.
     *
     * @param isCorrect признак правильности ответа
     * @param xp количество очков опыта, начисляемых за ответ
     */
    public void recordAnswer(boolean isCorrect, int xp) {
        answered++;
        if (isCorrect) {
            correct++;
        }
        xpEarned += xp;
        position++;
    }

    /**
     * Пропускает текущую карточку и перемещает позицию очереди вперёд.
     * Используется, если карточка была удалена во время учебной сессии.
     */
    public void skipCurrent() {
        position++;
    }
}