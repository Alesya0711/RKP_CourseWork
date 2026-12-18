package com.example.memorizer.service;

import com.example.memorizer.domain.CardTypeNames;
import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.Profile;
import com.example.memorizer.domain.entity.SessionLog;
import com.example.memorizer.domain.entity.StudySession;
import com.example.memorizer.domain.entity.UserCardProgress;
import com.example.memorizer.domain.enums.CardStatus;
import com.example.memorizer.dto.AnswerResult;
import com.example.memorizer.dto.SessionSummary;
import com.example.memorizer.dto.StudyCard;
import com.example.memorizer.dto.StudyOverview;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.FlashcardRepository;
import com.example.memorizer.repository.ProfileRepository;
import com.example.memorizer.repository.SessionLogRepository;
import com.example.memorizer.repository.StudySessionRepository;
import com.example.memorizer.repository.UserCardProgressRepository;
import com.example.memorizer.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Сервис управления процессом интервального повторения карточек.
 * <p>
 * Отвечает за формирование очереди карточек, запуск и завершение учебных
 * сессий, обработку ответов пользователя и обновление индивидуального
 * прогресса. Для расчёта следующих интервалов повторения использует
 * адаптивный алгоритм SM-2.
 * <p>
 * Также выполняет начисление очков опыта, обновление серии учебных дней
 * и проверку условий получения достижений.
 */
@Service
@RequiredArgsConstructor
public class StudyService {

    /** Максимальное количество карточек, включаемых в одну учебную сессию. */
    static final int MAX_CARDS_PER_SESSION = 50;

    /** Репозиторий для создания, поиска и обновления учебных сессий. */
    private final StudySessionRepository sessionRepository;

    /** Репозиторий для работы с историей ответов пользователя. */
    private final SessionLogRepository logRepository;

    /** Репозиторий для получения и обновления индивидуального прогресса по карточкам. */
    private final UserCardProgressRepository progressRepository;

    /** Репозиторий для поиска карточек и получения содержимого колод. */
    private final FlashcardRepository flashcardRepository;

    /** Репозиторий для получения и сохранения профилей пользователей. */
    private final ProfileRepository profileRepository;

    /** Репозиторий для получения ссылок на пользователей. */
    private final UserRepository userRepository;

    /** Калькулятор адаптивного алгоритма интервального повторения SM-2. */
    private final Sm2Calculator sm2Calculator;

    /** Компонент проверки текстовых ответов пользователя. */
    private final AnswerChecker answerChecker;

    /** Сервис начисления достижений по результатам учебной активности. */
    private final AchievementService achievementService;

    /** Источник текущего времени, используемый при работе с датами и интервалами. */
    private final Clock clock;

    /**
     * Получает сводную информацию о карточках, доступных для повторения.
     * <p>
     * Возвращает количество карточек с наступившим сроком повторения
     * и количество новых карточек с учётом дневного ограничения пользователя.
     *
     * @param userId идентификатор пользователя
     * @return сводная информация о доступных для изучения карточках
     */
    @Transactional(readOnly = true)
    public StudyOverview overview(Long userId) {
        Profile profile = requireProfile(userId);
        long due = progressRepository.countDue(userId, clock.instant());
        long available = progressRepository.countByUserIdAndStatus(userId, CardStatus.NEW);
        return new StudyOverview(due, Math.min(available, Math.max(profile.getDailyNewCards(), 0)));
    }

    /**
     * Создаёт новую учебную сессию и формирует очередь карточек для повторения.
     * <ul>
     *     <li>Если передан deckId, загружает все карточки указанной колоды.</li>
     *     <li>Если deckId равен null, подбирает просроченные и новые карточки
     *     в соответствии с алгоритмом SM-2 и дневным ограничением пользователя.</li>
     * </ul>
     * Количество карточек в очереди ограничивается значением
     * {@link #MAX_CARDS_PER_SESSION}.
     *
     * @param userId идентификатор пользователя
     * @param deckId идентификатор колоды; null для стандартного режима повторения
     * @return состояние созданной сессии или пустое значение, если карточек для повторения нет
     */
    @Transactional
    public Optional<StudySessionState> start(Long userId, Long deckId) {
        Profile profile = requireProfile(userId);
        Instant now = clock.instant();

        List<Long> cardIds = new ArrayList<>();

        if (deckId != null) {
            // 1. Форсированный режим: достаем все карточки конкретной колоды
            flashcardRepository.findByDeckId(deckId)
                    .forEach(card -> cardIds.add(card.getId()));
        } else {
            // 2. Умный режим SM-2: собираем только просроченные и новые карточки
            progressRepository.findDue(userId, now).forEach(p -> cardIds.add(p.getCard().getId()));

            if (profile.getDailyNewCards() > 0) {
                progressRepository.findNew(userId, PageRequest.of(0, profile.getDailyNewCards()))
                        .forEach(p -> cardIds.add(p.getCard().getId()));
            }
        }

        // Если карточек нет вообще (например, пустая колода)
        if (cardIds.isEmpty()) {
            return Optional.empty();
        }

        List<Long> queue = cardIds.size() > MAX_CARDS_PER_SESSION
                ? new ArrayList<>(cardIds.subList(0, MAX_CARDS_PER_SESSION)) : cardIds;

        StudySession session = new StudySession();
        session.setUser(userRepository.getReferenceById(userId));
        session.setStartTime(now);
        session = sessionRepository.save(session);

        return Optional.of(new StudySessionState(session.getId(), queue));
    }

    /**
     * Возвращает текущую карточку учебной сессии.
     * <p>
     * Если карточка была удалена после формирования очереди, пропускает её
     * и проверяет следующую. Для карточек с вводом ответа содержимое ответа
     * не передаётся в объект отображения.
     *
     * @param state текущее состояние учебной сессии
     * @return текущая карточка или пустое значение, если очередь исчерпана
     */
    @Transactional(readOnly = true)
    public Optional<StudyCard> currentCard(StudySessionState state) {
        while (!state.isExhausted()) {
            Optional<Flashcard> found = flashcardRepository.findById(state.currentCardId());
            if (found.isPresent()) {
                Flashcard card = found.get();
                boolean typed = isTyped(card);
                return Optional.of(new StudyCard(card.getId(), card.getQuestion(),
                        typed ? null : card.getAnswer(), typed, card.getDeck().getTitle(),
                        state.getPosition() + 1, state.size()));
            }
            state.skipCurrent();
        }
        return Optional.empty();
    }

    /**
     * Обрабатывает ответ пользователя на текущую карточку.
     * <p>
     * Для карточек с вводом ответа правильность определяется автоматически
     * с помощью {@link AnswerChecker}. Для остальных карточек используется
     * выбранная пользователем оценка.
     * <p>
     * На основании результата обновляет прогресс карточки, сохраняет запись
     * в истории ответов и изменяет состояние текущей учебной сессии.
     *
     * @param state текущее состояние учебной сессии
     * @param userId идентификатор пользователя
     * @param cardId идентификатор карточки
     * @param chosenGrade выбранная пользователем оценка ответа; может быть null для карточек с вводом ответа
     * @param input введённый пользователем текстовый ответ
     * @return результат проверки ответа с информацией о правильности и следующем интервале повторения
     * @throws ResourceNotFoundException если карточка с указанным идентификатором не найдена
     * @throws IllegalArgumentException если для карточки без ввода ответа не выбрана оценка
     */
    @Transactional
    public AnswerResult answer(StudySessionState state, Long userId, Long cardId,
                               AnswerGrade chosenGrade, String input) {
        Flashcard card = flashcardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Карточка не найдена"));
        boolean typed = isTyped(card);

        AnswerGrade grade;
        boolean correct;
        String userInput = null;
        if (typed) {
            userInput = input == null ? "" : input.trim();
            correct = answerChecker.matches(userInput, card.getExpectedAnswer());
            grade = correct ? AnswerGrade.REMEMBERED : AnswerGrade.FORGOT;
        } else {
            if (chosenGrade == null) {
                throw new IllegalArgumentException("Не выбрана оценка ответа");
            }
            grade = chosenGrade;
            correct = grade != AnswerGrade.FORGOT;
        }

        Instant now = clock.instant();
        UserCardProgress progress = progressRepository.findByUserIdAndCardId(userId, cardId)
                .orElseGet(() -> {
                    UserCardProgress created = new UserCardProgress();
                    created.setUser(userRepository.getReferenceById(userId));
                    created.setCard(card);
                    return created;
                });
        // История загружается до сохранения текущего ответа; калькулятор добавляет текущую оценку сам.
        List<SessionLog> recentLogs = logRepository
                .findTop5BySession_User_IdAndCard_IdOrderByReviewedAtDesc(userId, cardId);
        List<Integer> previousGrades = new ArrayList<>();
        for (SessionLog entry : recentLogs) {
            previousGrades.add((int) entry.getQualityGrade());
        }
        java.util.Collections.reverse(previousGrades); // калькулятор ожидает порядок от старого к новому
        sm2Calculator.apply(progress, grade, now, previousGrades);
        progressRepository.save(progress);

        SessionLog log = new SessionLog();
        log.setSession(sessionRepository.getReferenceById(state.getSessionId()));
        log.setCard(card);
        log.setUserInput(userInput);
        log.setCorrect(correct);
        log.setQualityGrade((short) grade.getQuality());
        log.setReviewedAt(now);
        logRepository.save(log);

        state.recordAnswer(correct, xpFor(grade));
        java.time.Duration nextInterval = java.time.Duration.between(now, progress.getNextReviewAt());
        return new AnswerResult(correct, grade, card.getAnswer(),
                sm2Calculator.describe(nextInterval), typed);
    }

    /**
     * Завершает учебную сессию и сохраняет её результаты.
     * <p>
     * Если в сессии не было обработано ни одного ответа, запись о ней удаляется.
     * В противном случае фиксируется время завершения, обновляются показатели
     * учебной активности профиля, начисляются очки опыта и проверяются условия
     * получения достижений.
     *
     * @param state состояние завершаемой учебной сессии
     * @param userId идентификатор пользователя
     * @return сводка результатов сессии, включая количество ответов,
     * правильных ответов, начисленный опыт, текущую серию дней и полученные достижения
     * @throws ResourceNotFoundException если учебная сессия не найдена
     */
    @Transactional
    public SessionSummary finish(StudySessionState state, Long userId) {
        StudySession session = sessionRepository.findById(state.getSessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Сессия не найдена"));
        Profile profile = requireProfile(userId);

        if (state.getAnswered() == 0) {
            sessionRepository.delete(session);
            return new SessionSummary(0, 0, 0, profile.getCurrentStreak(), List.of());
        }

        session.setEndTime(clock.instant());
        session.setTotalCards(state.getAnswered());
        sessionRepository.save(session);

        updateStreak(profile, LocalDate.now(clock));
        profile.setXpPoints(profile.getXpPoints() + state.getXpEarned());
        profileRepository.save(profile);

        List<String> achievements = achievementService.awardEarned(userId, profile);
        return new SessionSummary(state.getAnswered(), state.getCorrect(), state.getXpEarned(),
                profile.getCurrentStreak(), achievements);
    }

    /**
     * Обновляет текущую и максимальную серию последовательных дней учебной активности.
     * <p>
     * Если предыдущая активность была вчера, серия увеличивается.
     * Если пользователь пропустил более одного дня, серия начинается заново.
     * Повторная активность в тот же день не увеличивает серию.
     *
     * @param profile профиль пользователя
     * @param today текущая дата
     */
    private void updateStreak(Profile profile, LocalDate today) {
        LocalDate last = profile.getLastActivityDate();
        if (last == null || last.isBefore(today.minusDays(1))) {
            profile.setCurrentStreak(1);
        } else if (last.equals(today.minusDays(1))) {
            profile.setCurrentStreak(profile.getCurrentStreak() + 1);
        } else if (profile.getCurrentStreak() < 1) {
            profile.setCurrentStreak(1);
        }
        profile.setLongestStreak(Math.max(profile.getLongestStreak(), profile.getCurrentStreak()));
        profile.setLastActivityDate(today);
    }

    /**
     * Определяет количество очков опыта, начисляемых за ответ.
     *
     * @param grade оценка ответа пользователя
     * @return количество начисляемых очков опыта
     */
    private int xpFor(AnswerGrade grade) {
        return switch (grade) {
            case REMEMBERED -> 10;
            case HARD -> 5;
            case FORGOT -> 1;
        };
    }

    /**
     * Проверяет, относится ли карточка к типу с обязательным вводом ответа.
     *
     * @param card проверяемая карточка
     * @return true, если тип карточки соответствует типу {@link CardTypeNames#TYPED}
     */
    private boolean isTyped(Flashcard card) {
        return CardTypeNames.TYPED.equals(card.getCardType().getName());
    }

    /**
     * Находит профиль пользователя.
     *
     * @param userId идентификатор пользователя
     * @return найденный профиль
     * @throws ResourceNotFoundException если профиль пользователя не найден
     */
    private Profile requireProfile(Long userId) {
        return profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Профиль не найден"));
    }
}