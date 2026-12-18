package com.example.memorizer.service;

import com.example.memorizer.domain.CardTypeNames;
import com.example.memorizer.domain.entity.CardType;
import com.example.memorizer.domain.entity.Deck;
import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.Tag;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.entity.UserDeck;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CardServiceTest {

    @Mock
    private DeckService deckService;
    @Mock
    private FlashcardRepository flashcardRepository;
    @Mock
    private CardTypeRepository cardTypeRepository;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private UserDeckRepository userDeckRepository;
    @Mock
    private UserFavoriteRepository userFavoriteRepository;
    @Mock
    private ProgressService progressService;

    @InjectMocks
    private CardService cardService;

    private Deck deck;
    private CardType basic;
    private CardType typed;

    @BeforeEach
    void setUp() {
        User owner = new User();
        owner.setId(1L);
        deck = new Deck();
        deck.setId(5L);
        deck.setOwner(owner);

        basic = new CardType();
        basic.setId(1L);
        basic.setName(CardTypeNames.BASIC);
        typed = new CardType();
        typed.setId(2L);
        typed.setName(CardTypeNames.TYPED);
        when(cardTypeRepository.findById(1L)).thenReturn(Optional.of(basic));
        when(cardTypeRepository.findById(2L)).thenReturn(Optional.of(typed));
        when(deckService.getManageableDeck(5L, 1L, false)).thenReturn(deck);
        when(flashcardRepository.save(any(Flashcard.class))).thenAnswer(inv -> {
            Flashcard c = inv.getArgument(0);
            c.setId(77L);
            return c;
        });
        when(tagRepository.findByUserIdAndName(any(), any())).thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private CardForm form(Long typeId, String expected, String tags) {
        CardForm f = new CardForm();
        f.setCardTypeId(typeId);
        f.setQuestion(" Столица Франции? ");
        f.setAnswer(" Париж ");
        f.setExpectedAnswer(expected);
        f.setTags(tags);
        return f;
    }

    @Test
    void create_basicCard_createsProgressForEverySubscriber() {
        when(userDeckRepository.findByDeckId(5L))
                .thenReturn(List.of(new UserDeck(1L, 5L), new UserDeck(2L, 5L)));

        cardService.create(5L, form(1L, "ignored", null), 1L, false);

        ArgumentCaptor<Flashcard> captor = ArgumentCaptor.forClass(Flashcard.class);
        verify(flashcardRepository).save(captor.capture());
        Flashcard saved = captor.getValue();
        assertThat(saved.getQuestion()).isEqualTo("Столица Франции?");
        assertThat(saved.getAnswer()).isEqualTo("Париж");
        assertThat(saved.getExpectedAnswer()).isNull();
        verify(progressService).ensureProgress(eq(1L), any(Flashcard.class));
        verify(progressService).ensureProgress(eq(2L), any(Flashcard.class));
    }

    @Test
    void create_typedCardWithoutExpectedAnswer_isRejected() {
        assertThatThrownBy(() -> cardService.create(5L, form(2L, "  ", null), 1L, false))
                .isInstanceOf(FormFieldException.class)
                .extracting("field").isEqualTo("expectedAnswer");

        verify(flashcardRepository, never()).save(any());
    }

    @Test
    void create_typedCardKeepsExpectedAnswer() {
        when(userDeckRepository.findByDeckId(5L)).thenReturn(List.of());

        cardService.create(5L, form(2L, " paris ", null), 1L, false);

        ArgumentCaptor<Flashcard> captor = ArgumentCaptor.forClass(Flashcard.class);
        verify(flashcardRepository).save(captor.capture());
        assertThat(captor.getValue().getExpectedAnswer()).isEqualTo("paris");
    }

    @Test
    void create_parsesTagsAndRemovesDuplicates() {
        when(userDeckRepository.findByDeckId(5L)).thenReturn(List.of());

        cardService.create(5L, form(1L, null, " география, Европа ; география,,"), 1L, false);

        ArgumentCaptor<Flashcard> captor = ArgumentCaptor.forClass(Flashcard.class);
        verify(flashcardRepository).save(captor.capture());
        assertThat(captor.getValue().getTags()).extracting(Tag::getName)
                .containsExactlyInAnyOrder("география", "Европа");
    }

    @Test
    void create_tooLongTag_isRejected() {
        assertThatThrownBy(() -> cardService.create(5L, form(1L, null, "а".repeat(21)), 1L, false))
                .isInstanceOf(FormFieldException.class)
                .extracting("field").isEqualTo("tags");
    }

    @Test
    void create_byNonOwner_isDenied() {
        when(deckService.getManageableDeck(5L, 2L, false)).thenThrow(new AccessDeniedException("нет прав"));

        assertThatThrownBy(() -> cardService.create(5L, form(1L, null, null), 2L, false))
                .isInstanceOf(AccessDeniedException.class);

        verify(flashcardRepository, never()).save(any());
    }

    @Test
    void toggleFavorite_addsWhenAbsentAndRemovesWhenPresent() {
        Flashcard card = new Flashcard();
        card.setId(77L);
        card.setDeck(deck);
        when(flashcardRepository.findById(77L)).thenReturn(Optional.of(card));

        when(userFavoriteRepository.existsById(any())).thenReturn(false);
        cardService.toggleFavorite(77L, 1L);
        verify(userFavoriteRepository).save(any());

        when(userFavoriteRepository.existsById(any())).thenReturn(true);
        cardService.toggleFavorite(77L, 1L);
        verify(userFavoriteRepository).deleteById(any());
    }

    // ---------- Для REST API: id созданной карточки и просмотр одной карточки ----------

    @Test
    void create_returnsIdOfSavedCard() {
        Long id = cardService.create(5L, form(1L, null, null), 1L, false);

        assertThat(id).isEqualTo(77L);
    }

    private Flashcard savedCard(Long id, String... tagNames) {
        Flashcard card = new Flashcard();
        card.setId(id);
        card.setDeck(deck);
        deck.setTitle("География");
        card.setCardType(basic);
        card.setQuestion("Столица Франции?");
        card.setAnswer("Париж");
        card.setTags(new HashSet<>());
        for (String name : tagNames) {
            Tag tag = new Tag();
            tag.setName(name);
            card.getTags().add(tag);
        }
        return card;
    }

    @Test
    void view_returnsCardWithSortedTagsAndFavoriteFlag() {
        when(flashcardRepository.findById(77L)).thenReturn(Optional.of(savedCard(77L, "Европа", "география")));
        when(userFavoriteRepository.existsById(new UserFavoriteId(1L, 77L))).thenReturn(true);

        CardView view = cardService.view(77L, 1L);

        assertThat(view.getId()).isEqualTo(77L);
        assertThat(view.getDeckTitle()).isEqualTo("География");
        assertThat(view.getTags()).containsExactly("Европа", "география");
        assertThat(view.isFavorite()).isTrue();
        assertThat(view.isTyped()).isFalse();
        verify(deckService).getVisibleDeck(5L, 1L);
    }

    @Test
    void view_ofTypedCard_marksItAsTyped() {
        Flashcard card = savedCard(78L);
        card.setCardType(typed);
        when(flashcardRepository.findById(78L)).thenReturn(Optional.of(card));

        assertThat(cardService.view(78L, 1L).isTyped()).isTrue();
    }

    @Test
    void view_ofMissingCard_throwsNotFound() {
        when(flashcardRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> cardService.view(404L, 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
