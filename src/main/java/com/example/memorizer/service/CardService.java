package com.example.memorizer.service;

import com.example.memorizer.domain.CardTypeNames;
import com.example.memorizer.domain.entity.CardType;
import com.example.memorizer.domain.entity.Deck;
import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.Tag;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.entity.UserFavorite;
import com.example.memorizer.domain.entity.UserFavoriteId;
import com.example.memorizer.dto.CardForm;
import com.example.memorizer.dto.CardView;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.CardTypeRepository;
import com.example.memorizer.repository.FlashcardRepository;
import com.example.memorizer.repository.TagRepository;
import com.example.memorizer.repository.UserDeckRepository;
import com.example.memorizer.repository.UserFavoriteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Сервис управления учебными карточками.
 *
 * Обеспечивает получение типов карточек, просмотр карточек колоды
 * и избранного, создание, редактирование и удаление карточек,
 * а также управление тегами и избранными карточками пользователей.
 */
@Service
@RequiredArgsConstructor
public class CardService {

    /**
     * Максимальное количество тегов, которое можно назначить карточке.
     */
    private static final int MAX_TAGS = 10;

    /**
     * Максимальная длина названия одного тега.
     */
    private static final int MAX_TAG_LENGTH = 20;

    /**
     * Сервис управления учебными колодами и проверки доступа к ним.
     */
    private final DeckService deckService;

    /**
     * Репозиторий для выполнения операций с учебными карточками.
     */
    private final FlashcardRepository flashcardRepository;

    /**
     * Репозиторий для получения типов карточек.
     */
    private final CardTypeRepository cardTypeRepository;

    /**
     * Репозиторий для поиска и сохранения тегов.
     */
    private final TagRepository tagRepository;

    /**
     * Репозиторий для получения подписок пользователей на колоды.
     */
    private final UserDeckRepository userDeckRepository;

    /**
     * Репозиторий для управления избранными карточками пользователей.
     */
    private final UserFavoriteRepository userFavoriteRepository;

    /**
     * Сервис управления прогрессом изучения карточек.
     */
    private final ProgressService progressService;

    /**
     * Возвращает список всех доступных типов учебных карточек.
     *
     * Результат сохраняется в кэше с именем cardTypes.
     *
     * @return список типов карточек
     */
    @Transactional(readOnly = true)
    @Cacheable("cardTypes")
    public List<CardType> cardTypes() {
        return cardTypeRepository.findAll();
    }

    /**
     * Возвращает все карточки указанной колоды.
     *
     * Перед получением карточек проверяется доступ пользователя
     * к колоде. Для каждой карточки определяется, добавлена ли она
     * текущим пользователем в избранное.
     *
     * @param deckId идентификатор учебной колоды
     * @param userId идентификатор пользователя
     * @return список карточек колоды с информацией об избранном
     * @throws ResourceNotFoundException если колода не найдена
     */
    @Transactional(readOnly = true)
    public List<CardView> cardsOfDeck(Long deckId, Long userId) {
        deckService.getVisibleDeck(deckId, userId);
        Set<Long> favorites = favoriteIds(userId);
        return flashcardRepository.findByDeckId(deckId).stream()
                .map(c -> toView(c, favorites.contains(c.getId())))
                .toList();
    }

    /**
     * Возвращает список избранных карточек пользователя.
     *
     * Для каждой найденной карточки формируется представление,
     * в котором признак избранного установлен в true.
     *
     * @param userId идентификатор пользователя
     * @return список избранных карточек
     */
    @Transactional(readOnly = true)
    public List<CardView> favorites(Long userId) {
        Set<Long> ids = favoriteIds(userId);
        return flashcardRepository.findAllById(ids).stream()
                .map(c -> toView(c, true))
                .toList();
    }

    /**
     * Создаёт новую карточку в указанной колоде.
     *
     * Проверяет права пользователя на управление колодой,
     * заполняет данные карточки и сохраняет её.
     * После создания карточки обеспечивает создание записей прогресса
     * для всех пользователей, подписанных на колоду.
     * Также очищает кэш публичных колод.
     *
     * @param deckId идентификатор учебной колоды
     * @param form форма с данными новой карточки
     * @param userId идентификатор пользователя, выполняющего операцию
     * @param admin признак административных прав пользователя
     * @return идентификатор созданной карточки
     * @throws ResourceNotFoundException если колода не найдена
     * @throws FormFieldException если данные формы не прошли проверки
     */
    @CacheEvict(value = "publicDecks", allEntries = true)
    @Transactional
    public Long create(Long deckId, CardForm form, Long userId, boolean admin) {
        Deck deck = deckService.getManageableDeck(deckId, userId, admin);
        Flashcard card = new Flashcard();
        card.setDeck(deck);
        applyForm(card, form, deck);
        card = flashcardRepository.save(card);

        for (var subscription : userDeckRepository.findByDeckId(deckId)) {
            progressService.ensureProgress(subscription.getUserId(), card);
        }
        return card.getId();
    }

    /**
     * Возвращает представление одной карточки.
     *
     * Проверяет доступ пользователя к колоде, в которой находится карточка,
     * и определяет, добавлена ли карточка в избранное.
     *
     * @param cardId идентификатор карточки
     * @param userId идентификатор пользователя
     * @return представление карточки с признаком избранного
     * @throws ResourceNotFoundException если карточка или колода не найдена
     */
    @Transactional(readOnly = true)
    public CardView view(Long cardId, Long userId) {
        Flashcard card = requireCard(cardId);
        deckService.getVisibleDeck(card.getDeck().getId(), userId);
        boolean favorite = userFavoriteRepository.existsById(new UserFavoriteId(userId, cardId));
        return toView(card, favorite);
    }

    /**
     * Подготавливает форму с текущими данными карточки для редактирования.
     *
     * Проверяет права пользователя на управление колодой,
     * в которой находится карточка. Названия тегов объединяются
     * в строку через запятую.
     *
     * @param cardId идентификатор карточки
     * @param userId идентификатор пользователя
     * @param admin признак административных прав пользователя
     * @return заполненная форма редактирования карточки
     * @throws ResourceNotFoundException если карточка или колода не найдена
     */
    @Transactional(readOnly = true)
    public CardForm getForEdit(Long cardId, Long userId, boolean admin) {
        Flashcard card = requireCard(cardId);
        deckService.getManageableDeck(card.getDeck().getId(), userId, admin);

        CardForm form = new CardForm();
        form.setCardTypeId(card.getCardType().getId());
        form.setQuestion(card.getQuestion());
        form.setAnswer(card.getAnswer());
        form.setExpectedAnswer(card.getExpectedAnswer());
        form.setTags(card.getTags().stream().map(Tag::getName).sorted().collect(Collectors.joining(", ")));
        form.setDeckId(card.getDeck().getId());
        return form;
    }

    /**
     * Обновляет данные существующей карточки.
     *
     * Проверяет права пользователя на управление колодой,
     * применяет данные формы и сохраняет изменения.
     * После обновления очищает кэш публичных колод.
     *
     * @param cardId идентификатор изменяемой карточки
     * @param form форма с обновлёнными данными
     * @param userId идентификатор пользователя
     * @param admin признак административных прав пользователя
     * @return идентификатор колоды, в которой находится карточка
     * @throws ResourceNotFoundException если карточка или колода не найдена
     * @throws FormFieldException если данные формы не прошли проверки
     */
    @CacheEvict(value = "publicDecks", allEntries = true)
    @Transactional
    public Long update(Long cardId, CardForm form, Long userId, boolean admin) {
        Flashcard card = requireCard(cardId);
        Deck deck = deckService.getManageableDeck(card.getDeck().getId(), userId, admin);
        applyForm(card, form, deck);
        flashcardRepository.save(card);
        return deck.getId();
    }

    /**
     * Удаляет карточку из учебной колоды.
     *
     * Перед удалением проверяет права пользователя на управление колодой.
     * После удаления очищает кэш публичных колод.
     *
     * @param cardId идентификатор удаляемой карточки
     * @param userId идентификатор пользователя
     * @param admin признак административных прав пользователя
     * @return идентификатор колоды, в которой находилась карточка
     * @throws ResourceNotFoundException если карточка или колода не найдена
     */
    @CacheEvict(value = "publicDecks", allEntries = true)
    @Transactional
    public Long delete(Long cardId, Long userId, boolean admin) {
        Flashcard card = requireCard(cardId);
        Deck deck = deckService.getManageableDeck(card.getDeck().getId(), userId, admin);
        flashcardRepository.delete(card);
        return deck.getId();
    }

    /**
     * Переключает состояние избранного для указанной карточки.
     *
     * Если карточка уже находится в избранном пользователя,
     * соответствующая запись удаляется. В противном случае
     * карточка добавляется в избранное.
     * Перед изменением проверяется доступ пользователя к колоде.
     *
     * @param cardId идентификатор карточки
     * @param userId идентификатор пользователя
     * @return идентификатор колоды, в которой находится карточка
     * @throws ResourceNotFoundException если карточка или колода не найдена
     */
    @Transactional
    public Long toggleFavorite(Long cardId, Long userId) {
        Flashcard card = requireCard(cardId);
        Long deckId = card.getDeck().getId();
        deckService.getVisibleDeck(deckId, userId);

        UserFavoriteId id = new UserFavoriteId(userId, cardId);
        if (userFavoriteRepository.existsById(id)) {
            userFavoriteRepository.deleteById(id);
        } else {
            userFavoriteRepository.save(new UserFavorite(userId, cardId));
        }
        return deckId;
    }

    /**
     * Находит карточку по идентификатору.
     *
     * @param cardId идентификатор карточки
     * @return найденная сущность карточки
     * @throws ResourceNotFoundException если карточка не найдена
     */
    private Flashcard requireCard(Long cardId) {
        return flashcardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Карточка не найдена"));
    }

    /**
     * Получает идентификаторы карточек, добавленных пользователем
     * в избранное.
     *
     * @param userId идентификатор пользователя
     * @return множество идентификаторов избранных карточек
     */
    private Set<Long> favoriteIds(Long userId) {
        return userFavoriteRepository.findByUserId(userId).stream()
                .map(UserFavorite::getCardId)
                .collect(Collectors.toSet());
    }

    /**
     * Заполняет сущность карточки данными из формы.
     *
     * Проверяет существование выбранного типа карточки,
     * обрабатывает эталонный ответ и определяет необходимость
     * его сохранения для карточек с вводом ответа.
     * Также обновляет набор тегов карточки.
     *
     * @param card сущность карточки для заполнения
     * @param form форма с данными карточки
     * @param deck учебная колода, которой принадлежит карточка
     * @throws FormFieldException если тип карточки не найден
     * или отсутствует обязательный эталонный ответ
     */
    private void applyForm(Flashcard card, CardForm form, Deck deck) {
        CardType type = cardTypeRepository.findById(form.getCardTypeId())
                .orElseThrow(() -> new FormFieldException("cardTypeId", "Выберите тип карточки"));
        boolean typed = CardTypeNames.TYPED.equals(type.getName());

        String expected = form.getExpectedAnswer() == null || form.getExpectedAnswer().isBlank()
                ? null : form.getExpectedAnswer().trim();
        if (typed && expected == null) {
            throw new FormFieldException("expectedAnswer",
                    "Для карточки с вводом ответа укажите эталонный ответ");
        }

        card.setCardType(type);
        card.setQuestion(form.getQuestion().trim());
        card.setAnswer(form.getAnswer().trim());
        card.setExpectedAnswer(typed ? expected : null);

        Set<Tag> tags = resolveTags(form.getTags(), deck.getOwner());
        card.getTags().clear();
        card.getTags().addAll(tags);
    }

    /**
     * Разбирает строку с названиями тегов и находит существующие
     * либо создаёт новые теги для владельца колоды.
     *
     * Названия могут разделяться запятыми или точками с запятой.
     * Повторяющиеся названия удаляются. Проверяется максимальное
     * количество тегов и длина каждого названия.
     *
     * @param raw исходная строка с названиями тегов
     * @param owner владелец учебной колоды
     * @return множество найденных или созданных тегов
     * @throws FormFieldException если превышено допустимое
     * количество тегов или длина названия
     */
    private Set<Tag> resolveTags(String raw, User owner) {
        Set<Tag> result = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        Set<String> names = Arrays.stream(raw.split("[,;]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (names.size() > MAX_TAGS) {
            throw new FormFieldException("tags", "Не больше " + MAX_TAGS + " тегов");
        }
        for (String name : names) {
            if (name.length() > MAX_TAG_LENGTH) {
                throw new FormFieldException("tags", "Тег не длиннее " + MAX_TAG_LENGTH + " символов: " + name);
            }
            Tag tag = tagRepository.findByUserIdAndName(owner.getId(), name).orElseGet(() -> {
                Tag created = new Tag();
                created.setUser(owner);
                created.setName(name);
                return tagRepository.save(created);
            });
            result.add(tag);
        }
        return result;
    }

    /**
     * Преобразует сущность карточки в объект представления.
     *
     * Включает данные колоды, тип карточки, список тегов
     * и признак нахождения карточки в избранном.
     *
     * @param card сущность учебной карточки
     * @param favorite признак добавления карточки в избранное
     * @return объект представления карточки
     */
    private CardView toView(Flashcard card, boolean favorite) {
        CardType type = card.getCardType();
        return new CardView(card.getId(), card.getDeck().getId(), card.getDeck().getTitle(),
                card.getQuestion(), card.getAnswer(), card.getExpectedAnswer(),
                type.getName(), CardTypeNames.TYPED.equals(type.getName()),
                card.getTags().stream().map(Tag::getName).sorted().toList(), favorite);
    }
}