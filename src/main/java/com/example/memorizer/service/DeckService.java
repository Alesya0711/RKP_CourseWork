package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Deck;
import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.entity.UserDeck;
import com.example.memorizer.domain.entity.UserDeckId;
import com.example.memorizer.dto.DeckForm;
import com.example.memorizer.dto.DeckView;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Сервис управления учебными колодами.
 * Обеспечивает создание, просмотр, редактирование и удаление колод,
 * а также подписку пользователей на публичные колоды и отмену подписки.
 * Контролирует права доступа и поддерживает актуальность кэша публичных колод.
 */
@Service
@RequiredArgsConstructor
public class DeckService {

    /** Репозиторий для выполнения операций с учебными колодами. */
    private final DeckRepository deckRepository;

    /** Репозиторий для поиска пользователей системы. */
    private final UserRepository userRepository;

    /** Репозиторий для управления подписками на колоды. */
    private final UserDeckRepository userDeckRepository;

    /** Репозиторий для получения карточек и подсчёта их количества. */
    private final FlashcardRepository flashcardRepository;

    /** Сервис управления прогрессом изучения карточек. */
    private final ProgressService progressService;

    /** Репозиторий для удаления записей прогресса при отмене подписки. */
    private final UserCardProgressRepository userCardProgressRepository;
    /**
     * Возвращает колоды пользователя: созданные им и те, на которые он подписан.
     * Повторяющиеся колоды исключаются из результата.
     *
     * @param userId идентификатор пользователя
     * @return список колод пользователя с информацией о подписках
     */
    @Transactional(readOnly = true)
    public List<DeckView> myDecks(Long userId) {
        Map<Long, Deck> decks = new LinkedHashMap<>();
        deckRepository.findByOwnerId(userId).forEach(d -> decks.put(d.getId(), d));

        List<Long> subscribedIds = userDeckRepository.findByUserId(userId).stream()
                .map(UserDeck::getDeckId).toList();
        deckRepository.findAllById(subscribedIds).forEach(d -> decks.putIfAbsent(d.getId(), d));

        Set<Long> subscribed = new HashSet<>(subscribedIds);
        return decks.values().stream()
                .map(d -> toView(d, userId, subscribed.contains(d.getId())))
                .toList();
    }

    /**
     * Возвращает список публичных колод.
     * Для каждой колоды определяется, подписан ли на неё текущий пользователь.
     * Результат кэшируется отдельно для каждого пользователя.
     *
     * @param userId идентификатор пользователя
     * @return список публичных колод
     */
    @Cacheable(value = "publicDecks", key = "#userId")
    @Transactional(readOnly = true)
    public List<DeckView> publicDecks(Long userId) {
        return deckRepository.findByPublicDeckTrue().stream()
                .map(d -> toView(d, userId, userDeckRepository.existsById(new UserDeckId(userId, d.getId()))))
                .toList();
    }

    /**
     * Возвращает подробную информацию о колоде, доступной пользователю.
     *
     * @param deckId идентификатор колоды
     * @param userId идентификатор пользователя
     * @return представление колоды
     * @throws ResourceNotFoundException если колода не найдена
     * @throws AccessDeniedException если у пользователя нет доступа к колоде
     */
    @Transactional(readOnly = true)
    public DeckView getDeckView(Long deckId, Long userId) {
        Deck deck = getVisibleDeck(deckId, userId);
        return toView(deck, userId, userDeckRepository.existsById(new UserDeckId(userId, deckId)));
    }

    /**
     * Подготавливает форму редактирования колоды.
     * Изменять колоду может её владелец или администратор.
     *
     * @param deckId идентификатор колоды
     * @param userId идентификатор пользователя
     * @param admin признак наличия административных прав
     * @return форма с текущими данными колоды
     * @throws ResourceNotFoundException если колода не найдена
     * @throws AccessDeniedException если пользователь не имеет права изменять колоду
     */
    @Transactional(readOnly = true)
    public DeckForm getForEdit(Long deckId, Long userId, boolean admin) {
        Deck deck = getManageableDeck(deckId, userId, admin);
        DeckForm form = new DeckForm();
        form.setTitle(deck.getTitle());
        form.setDescription(deck.getDescription());
        form.setPublicDeck(deck.isPublicDeck());
        form.setSystemDeck(deck.isSystemDeck());
        return form;
    }

    /**
     * Создаёт новую колоду и автоматически подписывает на неё владельца,
     * чтобы он мог изучать содержащиеся в ней карточки.
     * После создания очищает кэш публичных колод.
     *
     * @param form форма с данными новой колоды
     * @param userId идентификатор владельца
     * @param admin признак наличия административных прав
     * @return сохранённая сущность колоды
     * @throws ResourceNotFoundException если пользователь не найден
     */
    @CacheEvict(value = "publicDecks", allEntries = true)
    @Transactional
    public Deck create(DeckForm form, Long userId, boolean admin) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        Deck deck = new Deck();
        deck.setOwner(owner);
        applyForm(form, deck, admin);
        deck = deckRepository.save(deck);
        userDeckRepository.save(new UserDeck(userId, deck.getId()));
        return deck;
    }

    /**
     * Изменяет данные существующей колоды.
     * Операция доступна владельцу колоды или администратору.
     * После изменения очищает кэш публичных колод.
     *
     * @param deckId идентификатор изменяемой колоды
     * @param form форма с обновлёнными данными
     * @param userId идентификатор пользователя
     * @param admin признак наличия административных прав
     * @throws ResourceNotFoundException если колода не найдена
     * @throws AccessDeniedException если пользователь не имеет права изменять колоду
     */
    @CacheEvict(value = "publicDecks", allEntries = true)
    @Transactional
    public void update(Long deckId, DeckForm form, Long userId, boolean admin) {
        Deck deck = getManageableDeck(deckId, userId, admin);
        applyForm(form, deck, admin);
        deckRepository.save(deck);
    }

    /**
     * Удаляет колоду.
     * Связанные карточки, подписки и записи прогресса удаляются каскадно
     * в соответствии с настройками базы данных.
     * После удаления очищает кэш публичных колод.
     *
     * @param deckId идентификатор удаляемой колоды
     * @param userId идентификатор пользователя
     * @param admin признак наличия административных прав
     * @throws ResourceNotFoundException если колода не найдена
     * @throws AccessDeniedException если пользователь не имеет права удалять колоду
     */
    @CacheEvict(value = "publicDecks", allEntries = true)
    @Transactional
    public void delete(Long deckId, Long userId, boolean admin) {
        Deck deck = getManageableDeck(deckId, userId, admin);
        deckRepository.delete(deck);
    }

    /**
     * Подписывает пользователя на колоду.
     * Если подписка уже существует, метод завершает работу без изменений.
     * При новой подписке создаются записи прогресса для всех карточек колоды.
     * Очищает кэш публичных колод для текущего пользователя.
     *
     * @param deckId идентификатор колоды
     * @param userId идентификатор пользователя
     * @throws ResourceNotFoundException если колода не найдена
     * @throws AccessDeniedException если колода недоступна пользователю
     */
    @CacheEvict(value = "publicDecks", key = "#userId")
    @Transactional
    public void subscribe(Long deckId, Long userId) {
        getVisibleDeck(deckId, userId);
        if (userDeckRepository.existsById(new UserDeckId(userId, deckId))) {
            return;
        }
        userDeckRepository.save(new UserDeck(userId, deckId));
        for (Flashcard card : flashcardRepository.findByDeckId(deckId)) {
            progressService.ensureProgress(userId, card);
        }
    }

    /**
     * Отменяет подписку пользователя на колоду.
     * Сначала удаляет прогресс пользователя по карточкам этой колоды,
     * затем удаляет запись о подписке.
     * Очищает кэш публичных колод для текущего пользователя.
     *
     * @param userId идентификатор пользователя
     * @param deckId идентификатор колоды
     */
    @CacheEvict(value = "publicDecks", key = "#userId")
    @Transactional
    public void unsubscribe(Long userId, Long deckId) {
        // 1. Сначала удаляем весь прогресс пользователя по карточкам этой колоды
        userCardProgressRepository.deleteByUserIdAndCardDeckId(userId, deckId);

        // 2. Затем удаляем саму подписку
        UserDeckId userDeckId = new UserDeckId(userId, deckId);
        if (userDeckRepository.existsById(userDeckId)) {
            userDeckRepository.deleteById(userDeckId);
        }
    }

    /**
     * Находит колоду, доступную пользователю для просмотра.
     * Доступ разрешён владельцу, подписчику или любому пользователю,
     * если колода является публичной.
     *
     * @param deckId идентификатор колоды
     * @param userId идентификатор пользователя
     * @return найденная доступная колода
     * @throws ResourceNotFoundException если колода не найдена
     * @throws AccessDeniedException если колода недоступна пользователю
     */
    @Transactional(readOnly = true)
    public Deck getVisibleDeck(Long deckId, Long userId) {
        Deck deck = requireDeck(deckId);
        boolean visible = deck.isPublicDeck()
                || deck.getOwner().getId().equals(userId)
                || userDeckRepository.existsById(new UserDeckId(userId, deckId));
        if (!visible) {
            throw new AccessDeniedException("Колода недоступна");
        }
        return deck;
    }

    /**
     * Находит колоду, доступную пользователю для изменения.
     * Изменять колоду может её владелец или администратор.
     *
     * @param deckId идентификатор колоды
     * @param userId идентификатор пользователя
     * @param admin признак наличия административных прав
     * @return найденная колода
     * @throws ResourceNotFoundException если колода не найдена
     * @throws AccessDeniedException если пользователь не имеет права изменять колоду
     */
    @Transactional(readOnly = true)
    public Deck getManageableDeck(Long deckId, Long userId, boolean admin) {
        Deck deck = requireDeck(deckId);
        if (!admin && !deck.getOwner().getId().equals(userId)) {
            throw new AccessDeniedException("Нет прав на изменение этой колоды");
        }
        return deck;
    }

    /**
     * Находит колоду по идентификатору.
     *
     * @param deckId идентификатор колоды
     * @return найденная сущность колоды
     * @throws ResourceNotFoundException если колода не найдена
     */
    private Deck requireDeck(Long deckId) {
        return deckRepository.findById(deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Колода не найдена"));
    }

    /**
     * Переносит данные из формы в сущность колоды.
     * Системная колода может быть создана или назначена только администратором.
     * Системные колоды автоматически становятся публичными.
     *
     * @param form форма с данными колоды
     * @param deck сущность колоды для заполнения
     * @param admin признак наличия административных прав
     */
    private void applyForm(DeckForm form, Deck deck, boolean admin) {
        deck.setTitle(form.getTitle().trim());
        String description = form.getDescription();
        deck.setDescription(description == null || description.isBlank() ? null : description.trim());
        boolean system = admin && form.isSystemDeck();
        deck.setSystemDeck(system);
        deck.setPublicDeck(system || form.isPublicDeck());
    }

    /**
     * Преобразует сущность колоды в объект представления.
     * Добавляет сведения о владельце, принадлежности текущему пользователю,
     * подписке и количестве карточек.
     *
     * @param deck сущность колоды
     * @param userId идентификатор текущего пользователя
     * @param subscribed признак наличия подписки пользователя на колоду
     * @return объект представления колоды
     */
    private DeckView toView(Deck deck, Long userId, boolean subscribed) {
        return new DeckView(deck.getId(), deck.getTitle(), deck.getDescription(),
                deck.isPublicDeck(), deck.isSystemDeck(),
                deck.getOwner().getUsername(), deck.getOwner().getId().equals(userId),
                subscribed, flashcardRepository.countByDeckId(deck.getId()));
    }
}