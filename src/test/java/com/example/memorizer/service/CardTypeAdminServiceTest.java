package com.example.memorizer.service;

import com.example.memorizer.domain.CardTypeNames;
import com.example.memorizer.domain.entity.CardType;
import com.example.memorizer.dto.CardTypeForm;
import com.example.memorizer.dto.CardTypeView;
import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.repository.CardTypeRepository;
import com.example.memorizer.repository.FlashcardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CardTypeAdminServiceTest {

    @Mock
    private CardTypeRepository cardTypeRepository;
    @Mock
    private FlashcardRepository flashcardRepository;

    @InjectMocks
    private CardTypeAdminService service;

    private CardType basic;
    private CardType custom;

    private CardType type(Long id, String name) {
        CardType t = new CardType();
        t.setId(id);
        t.setName(name);
        return t;
    }

    private CardTypeForm form(String name) {
        CardTypeForm f = new CardTypeForm();
        f.setName(name);
        return f;
    }

    @BeforeEach
    void setUp() {
        basic = type(1L, CardTypeNames.BASIC);
        custom = type(5L, "Формула");
        when(cardTypeRepository.findById(1L)).thenReturn(Optional.of(basic));
        when(cardTypeRepository.findById(5L)).thenReturn(Optional.of(custom));
        when(flashcardRepository.countByCardTypeId(any())).thenReturn(0L);
    }

    @Test
    void create_savesTrimmedName() {
        service.create(form("  Дата  "));

        ArgumentCaptor<CardType> captor = ArgumentCaptor.forClass(CardType.class);
        verify(cardTypeRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Дата");
    }

    @Test
    void create_duplicateNameIgnoringCase_isRejected() {
        when(cardTypeRepository.existsByNameIgnoreCase("формула")).thenReturn(true);

        assertThatThrownBy(() -> service.create(form("формула")))
                .isInstanceOf(FormFieldException.class)
                .extracting("field").isEqualTo("name");

        verify(cardTypeRepository, never()).save(any());
    }

    @Test
    void rename_builtInType_isForbidden() {
        assertThatThrownBy(() -> service.rename(1L, form("Другое")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rename_customType_updatesName() {
        service.rename(5L, form("Формулы"));

        assertThat(custom.getName()).isEqualTo("Формулы");
        verify(cardTypeRepository).save(custom);
    }

    @Test
    void rename_toNameOfAnotherType_isRejected() {
        when(cardTypeRepository.existsByNameIgnoreCase("Дата")).thenReturn(true);

        assertThatThrownBy(() -> service.rename(5L, form("Дата")))
                .isInstanceOf(FormFieldException.class);
    }

    @Test
    void rename_changingOnlyCase_isAllowed() {
        when(cardTypeRepository.existsByNameIgnoreCase("формула")).thenReturn(true);

        service.rename(5L, form("формула"));

        assertThat(custom.getName()).isEqualTo("формула");
    }

    @Test
    void delete_builtInType_isForbidden() {
        assertThatThrownBy(() -> service.delete(1L)).isInstanceOf(BusinessRuleException.class);

        verify(cardTypeRepository, never()).delete(any());
    }

    @Test
    void delete_typeUsedInCards_isForbidden() {
        when(flashcardRepository.countByCardTypeId(5L)).thenReturn(3L);

        assertThatThrownBy(() -> service.delete(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("3");

        verify(cardTypeRepository, never()).delete(any());
    }

    @Test
    void delete_unusedCustomType_isDeleted() {
        service.delete(5L);

        verify(cardTypeRepository).delete(custom);
    }

    @Test
    void list_marksBuiltInTypesAndCountsUsage() {
        when(cardTypeRepository.findAll()).thenReturn(List.of(custom, basic));
        when(flashcardRepository.countByCardTypeId(1L)).thenReturn(10L);

        List<CardTypeView> views = service.list();

        assertThat(views).extracting(CardTypeView::getName).containsExactly(CardTypeNames.BASIC, "Формула");
        assertThat(views.get(0).isProtectedType()).isTrue();
        assertThat(views.get(0).getUsage()).isEqualTo(10);
        assertThat(views.get(1).isProtectedType()).isFalse();
    }
}
