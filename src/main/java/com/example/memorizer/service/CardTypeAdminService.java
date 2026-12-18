package com.example.memorizer.service;

import com.example.memorizer.domain.CardTypeNames;
import com.example.memorizer.domain.entity.CardType;
import com.example.memorizer.dto.CardTypeForm;
import com.example.memorizer.dto.CardTypeView;
import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.repository.CardTypeRepository;
import com.example.memorizer.repository.FlashcardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Сервис административного управления типами учебных карточек.
 * Обеспечивает просмотр, создание, переименование и удаление типов.
 * Встроенные типы нельзя изменять и удалять, поскольку от их названий
 * зависит логика проведения сессий повторения.
 */
@Service
@RequiredArgsConstructor
public class CardTypeAdminService {

    /**
     * Названия встроенных типов карточек, защищённых от изменения и удаления.
     */
    private static final Set<String> PROTECTED =
            Set.of(CardTypeNames.BASIC, CardTypeNames.TYPED);

    /** Репозиторий для работы с типами карточек. */
    private final CardTypeRepository cardTypeRepository;

    /** Репозиторий для подсчёта карточек, использующих определённый тип. */
    private final FlashcardRepository flashcardRepository;

    /**
     * Возвращает список типов карточек для административной панели.
     * Для каждого типа дополнительно определяется количество использующих его
     * карточек и признак принадлежности к встроенным типам.
     *
     * @return список типов карточек с дополнительной информацией
     */
    @Transactional(readOnly = true)
    public List<CardTypeView> list() {
        return cardTypeRepository.findAll().stream()
                .sorted(Comparator.comparing(CardType::getId))
                .map(t -> new CardTypeView(t.getId(), t.getName(),
                        flashcardRepository.countByCardTypeId(t.getId()), PROTECTED.contains(t.getName())))
                .toList();
    }

    /**
     * Подготавливает форму для редактирования типа карточки.
     *
     * @param id идентификатор типа карточки
     * @return форма с текущим названием типа
     * @throws ResourceNotFoundException если тип карточки не найден
     */
    @Transactional(readOnly = true)
    public CardTypeForm getForEdit(Long id) {
        CardTypeForm form = new CardTypeForm();
        form.setName(require(id).getName());
        return form;
    }

    /**
     * Создаёт новый тип карточек.
     * Перед сохранением проверяет уникальность названия без учёта регистра.
     * После изменения очищает кэш типов карточек.
     *
     * @param form форма с данными нового типа
     * @throws FormFieldException если тип с таким названием уже существует
     */
    @Transactional
    @CacheEvict(value = "cardTypes", allEntries = true)
    public void create(CardTypeForm form) {
        String name = form.getName().trim();
        if (cardTypeRepository.existsByNameIgnoreCase(name)) {
            throw new FormFieldException("name", "Тип с таким названием уже есть");
        }
        CardType type = new CardType();
        type.setName(name);
        cardTypeRepository.save(type);
    }

    /**
     * Переименовывает существующий тип карточек.
     * Встроенные типы защищены от переименования. Новое название должно быть
     * уникальным без учёта регистра.
     * После изменения очищает кэш типов карточек.
     *
     * @param id идентификатор изменяемого типа
     * @param form форма с новым названием
     * @throws ResourceNotFoundException если тип карточки не найден
     * @throws BusinessRuleException если предпринимается попытка переименовать встроенный тип
     * @throws FormFieldException если новое название уже используется другим типом
     */
    @CacheEvict(value = "cardTypes", allEntries = true)
    @Transactional
    public void rename(Long id, CardTypeForm form) {
        CardType type = require(id);
        if (PROTECTED.contains(type.getName())) {
            throw new BusinessRuleException("Встроенный тип нельзя переименовать");
        }
        String name = form.getName().trim();
        if (!name.equalsIgnoreCase(type.getName()) && cardTypeRepository.existsByNameIgnoreCase(name)) {
            throw new FormFieldException("name", "Тип с таким названием уже есть");
        }
        type.setName(name);
        cardTypeRepository.save(type);
    }

    /**
     * Удаляет тип карточек, если он не является встроенным
     * и не используется ни одной учебной карточкой.
     * После удаления очищает кэш типов карточек.
     *
     * @param id идентификатор удаляемого типа
     * @throws ResourceNotFoundException если тип карточки не найден
     * @throws BusinessRuleException если тип встроенный или используется карточками
     */
    @CacheEvict(value = "cardTypes", allEntries = true)
    @Transactional
    public void delete(Long id) {
        CardType type = require(id);
        if (PROTECTED.contains(type.getName())) {
            throw new BusinessRuleException("Встроенный тип нельзя удалить");
        }
        long usage = flashcardRepository.countByCardTypeId(id);
        if (usage > 0) {
            throw new BusinessRuleException("Тип используется в карточках (" + usage + "), удалить его нельзя");
        }
        cardTypeRepository.delete(type);
    }

    /**
     * Находит тип карточки по идентификатору.
     *
     * @param id идентификатор типа карточки
     * @return найденная сущность типа карточки
     * @throws ResourceNotFoundException если тип карточки не найден
     */
    private CardType require(Long id) {
        return cardTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Тип карточки не найден"));
    }
}