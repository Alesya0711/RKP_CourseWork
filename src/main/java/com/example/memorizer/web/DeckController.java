package com.example.memorizer.web;

import com.example.memorizer.domain.entity.Deck;
import com.example.memorizer.domain.entity.User;
import com.example.memorizer.dto.DeckForm;
import com.example.memorizer.dto.DeckView;
import com.example.memorizer.repository.UserRepository;
import com.example.memorizer.service.CardService;
import com.example.memorizer.service.DeckService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Страницы колод: список, публичные колоды, просмотр, создание, редактирование, подписка. */
@Controller
@RequestMapping("/decks")
@RequiredArgsConstructor
public class DeckController {

    private final DeckService deckService;
    private final CardService cardService;
    private final CurrentUserResolver current;
    private final UserRepository userService;

    @GetMapping
    public String myDecks(Authentication auth, Model model) {
        model.addAttribute("decks", deckService.myDecks(current.id(auth)));
        return "decks";
    }

    @GetMapping("/public")
    public String publicDecks(Authentication auth, Model model) {
        model.addAttribute("decks", deckService.publicDecks(current.id(auth)));
        return "public-decks";
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Authentication auth, Model model) {
        Long userId = current.id(auth);
        DeckView deck = deckService.getDeckView(id, userId);
        model.addAttribute("deck", deck);
        model.addAttribute("cards", cardService.cardsOfDeck(id, userId));
        model.addAttribute("manage", deck.isOwned() || current.isAdmin(auth));
        return "deck";
    }

    @GetMapping("/new")
    public String newForm(Authentication auth, Model model) {
        model.addAttribute("form", new DeckForm());
        fillForm(model, "Новая колода", "/decks", auth);
        return "deck-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") DeckForm form, BindingResult result,
                         Authentication auth, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            fillForm(model, "Новая колода", "/decks", auth);
            return "deck-form";
        }
        Deck deck = deckService.create(form, current.id(auth), current.isAdmin(auth));
        redirect.addFlashAttribute("message", "Колода создана");
        return "redirect:/decks/" + deck.getId();
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("form", deckService.getForEdit(id, current.id(auth), current.isAdmin(auth)));
        fillForm(model, "Редактирование колоды", "/decks/" + id + "/edit", auth);
        return "deck-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") DeckForm form,
                         BindingResult result, Authentication auth, Model model,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            fillForm(model, "Редактирование колоды", "/decks/" + id + "/edit", auth);
            return "deck-form";
        }
        deckService.update(id, form, current.id(auth), current.isAdmin(auth));
        redirect.addFlashAttribute("message", "Изменения сохранены");
        return "redirect:/decks/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        deckService.delete(id, current.id(auth), current.isAdmin(auth));
        redirect.addFlashAttribute("message", "Колода удалена");
        return "redirect:/decks";
    }

    @PostMapping("/{id}/subscribe")
    public String subscribe(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        deckService.subscribe(id, current.id(auth));
        redirect.addFlashAttribute("message", "Вы подписались на колоду");
        return "redirect:/decks/" + id;
    }

    @PostMapping("/{id}/unsubscribe")
    public String unsubscribe(@PathVariable("id") Long deckId, Principal principal, RedirectAttributes attributes) {
        // Распаковываем Optional с помощью .orElseThrow()
        User user = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

        // Теперь user.getId() отработает корректно
        deckService.unsubscribe(user.getId(), deckId);

        attributes.addFlashAttribute("message", "Вы отписались от колоды, прогресс удален");
        return "redirect:/decks";
    }

    private void fillForm(Model model, String pageTitle, String action, Authentication auth) {
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("formAction", action);
        model.addAttribute("admin", current.isAdmin(auth));
    }
}
