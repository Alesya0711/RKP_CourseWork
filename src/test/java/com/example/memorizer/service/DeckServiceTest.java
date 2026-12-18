package com.example.memorizer.service;

import com.example.memorizer.domain.entity.Deck;
import com.example.memorizer.domain.entity.Flashcard;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.entity.UserDeck;
import com.example.memorizer.dto.DeckForm;
import com.example.memorizer.repository.DeckRepository;
import com.example.memorizer.repository.FlashcardRepository;
import com.example.memorizer.repository.UserCardProgressRepository;
import com.example.memorizer.repository.UserDeckRepository;
import com.example.memorizer.repository.UserRepository;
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

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DeckServiceTest {

    @Mock
    private DeckRepository deckRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserDeckRepository userDeckRepository;
    @Mock
    private FlashcardRepository flashcardRepository;
    @Mock
    private UserCardProgressRepository progressRepository;
    @Mock
    private ProgressService progressService;

    @InjectMocks
    private DeckService deckService;

    private User owner;
    private User other;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setUsername("owner");
        other = new User();
        other.setId(2L);
        other.setUsername("other");
    }

    private Deck deck(Long id, User ownerOfDeck, boolean publicDeck) {
        Deck d = new Deck();
        d.setId(id);
        d.setOwner(ownerOfDeck);
        d.setTitle("Колода");
        d.setPublicDeck(publicDeck);
        return d;
    }

    private DeckForm form(boolean publicDeck, boolean systemDeck) {
        DeckForm f = new DeckForm();
        f.setTitle("  Английский ");
        f.setDescription("  ");
        f.setPublicDeck(publicDeck);
        f.setSystemDeck(systemDeck);
        return f;
    }

    @Test
    void create_subscribesOwnerAndTrimsFields() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(deckRepository.save(any(Deck.class))).thenAnswer(inv -> {
            Deck d = inv.getArgument(0);
            d.setId(10L);
            return d;
        });

        Deck created = deckService.create(form(false, false), 1L, false);

        assertThat(created.getTitle()).isEqualTo("Английский");
        assertThat(created.getDescription()).isNull();
        ArgumentCaptor<UserDeck> captor = ArgumentCaptor.forClass(UserDeck.class);
        verify(userDeckRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getDeckId()).isEqualTo(10L);
    }

    @Test
    void create_systemFlagIsIgnoredForRegularUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(deckRepository.save(any(Deck.class))).thenAnswer(inv -> inv.getArgument(0));

        Deck created = deckService.create(form(false, true), 1L, false);

        assertThat(created.isSystemDeck()).isFalse();
        assertThat(created.isPublicDeck()).isFalse();
    }

    @Test
    void create_systemDeckByAdminIsAlsoPublic() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(deckRepository.save(any(Deck.class))).thenAnswer(inv -> inv.getArgument(0));

        Deck created = deckService.create(form(false, true), 1L, true);

        assertThat(created.isSystemDeck()).isTrue();
        assertThat(created.isPublicDeck()).isTrue();
    }

    @Test
    void subscribe_createsProgressForEveryCard() {
        Deck publicDeck = deck(5L, owner, true);
        when(deckRepository.findById(5L)).thenReturn(Optional.of(publicDeck));
        when(userDeckRepository.existsById(any())).thenReturn(false);
        Flashcard c1 = new Flashcard();
        c1.setId(100L);
        Flashcard c2 = new Flashcard();
        c2.setId(101L);
        when(flashcardRepository.findByDeckId(5L)).thenReturn(List.of(c1, c2));

        deckService.subscribe(5L, 2L);

        verify(userDeckRepository).save(any(UserDeck.class));
        verify(progressService).ensureProgress(2L, c1);
        verify(progressService).ensureProgress(2L, c2);
    }

    @Test
    void subscribe_whenAlreadySubscribed_doesNothing() {
        when(deckRepository.findById(5L)).thenReturn(Optional.of(deck(5L, owner, true)));
        when(userDeckRepository.existsById(any())).thenReturn(true);

        deckService.subscribe(5L, 2L);

        verify(userDeckRepository, never()).save(any());
        verify(progressService, never()).ensureProgress(any(), any());
    }

    @Test
    void subscribe_toPrivateForeignDeck_isDenied() {
        when(deckRepository.findById(5L)).thenReturn(Optional.of(deck(5L, owner, false)));
        when(userDeckRepository.existsById(any())).thenReturn(false);

        assertThatThrownBy(() -> deckService.subscribe(5L, 2L))
                .isInstanceOf(AccessDeniedException.class);

        verify(userDeckRepository, never()).save(any());
    }

    @Test
    void update_byNonOwner_isDenied() {
        when(deckRepository.findById(5L)).thenReturn(Optional.of(deck(5L, owner, true)));

        assertThatThrownBy(() -> deckService.update(5L, form(true, false), 2L, false))
                .isInstanceOf(AccessDeniedException.class);

        verify(deckRepository, never()).save(any());
    }

    @Test
    void delete_byAdmin_isAllowed() {
        Deck d = deck(5L, owner, true);
        when(deckRepository.findById(5L)).thenReturn(Optional.of(d));

        deckService.delete(5L, 2L, true);

        verify(deckRepository).delete(d);
    }

    @Test
    void unsubscribe_removesSubscriptionAndProgress() {
        when(userDeckRepository.existsById(any())).thenReturn(true);

        deckService.unsubscribe(5L, 2L);

        verify(userDeckRepository, times(1)).deleteById(any());
        verify(progressRepository).deleteByUserIdAndCardDeckId(eq(2L), eq(5L));
    }
}
