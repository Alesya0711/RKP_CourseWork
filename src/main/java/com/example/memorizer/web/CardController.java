package com.example.memorizer.web;

import com.example.memorizer.domain.CardTypeNames;
import com.example.memorizer.dto.CardForm;
import com.example.memorizer.exception.FormFieldException;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Страницы карточек и избранного. */
@Controller
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;
    private final DeckService deckService;
    private final CurrentUserResolver current;

    @GetMapping("/decks/{deckId}/cards/new")
    public String newForm(@PathVariable Long deckId, Authentication auth, Model model) {
        deckService.getManageableDeck(deckId, current.id(auth), current.isAdmin(auth));
        CardForm form = new CardForm();
        form.setDeckId(deckId);
        model.addAttribute("form", form);
        fillForm(model, "Новая карточка", "/decks/" + deckId + "/cards");
        return "card-form";
    }

    @PostMapping("/decks/{deckId}/cards")
    public String create(@PathVariable Long deckId, @Valid @ModelAttribute("form") CardForm form,
                         BindingResult result, Authentication auth, Model model,
                         RedirectAttributes redirect) {
        String action = "/decks/" + deckId + "/cards";
        if (result.hasErrors()) {
            fillForm(model, "Новая карточка", action);
            return "card-form";
        }
        try {
            cardService.create(deckId, form, current.id(auth), current.isAdmin(auth));
        } catch (FormFieldException e) {
            result.rejectValue(e.getField(), "invalid", e.getMessage());
            fillForm(model, "Новая карточка", action);
            return "card-form";
        }
        redirect.addFlashAttribute("message", "Карточка добавлена");
        return "redirect:/decks/" + deckId;
    }

    @GetMapping("/cards/{id}/edit")
    public String editForm(@PathVariable Long id, Authentication auth, Model model) {
        model.addAttribute("form", cardService.getForEdit(id, current.id(auth), current.isAdmin(auth)));
        fillForm(model, "Редактирование карточки", "/cards/" + id + "/edit");
        return "card-form";
    }

    @PostMapping("/cards/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CardForm form,
                         BindingResult result, Authentication auth, Model model,
                         RedirectAttributes redirect) {
        String action = "/cards/" + id + "/edit";
        if (result.hasErrors()) {
            fillForm(model, "Редактирование карточки", action);
            return "card-form";
        }
        Long deckId;
        try {
            deckId = cardService.update(id, form, current.id(auth), current.isAdmin(auth));
        } catch (FormFieldException e) {
            result.rejectValue(e.getField(), "invalid", e.getMessage());
            fillForm(model, "Редактирование карточки", action);
            return "card-form";
        }
        redirect.addFlashAttribute("message", "Карточка сохранена");
        return "redirect:/decks/" + deckId;
    }

    @PostMapping("/cards/{id}/delete")
    public String delete(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        Long deckId = cardService.delete(id, current.id(auth), current.isAdmin(auth));
        redirect.addFlashAttribute("message", "Карточка удалена");
        return "redirect:/decks/" + deckId;
    }

    @PostMapping("/cards/{id}/favorite")
    public String toggleFavorite(@PathVariable Long id,
                                 @RequestParam(required = false) String from,
                                 Authentication auth) {
        Long deckId = cardService.toggleFavorite(id, current.id(auth));
        return "favorites".equals(from) ? "redirect:/favorites" : "redirect:/decks/" + deckId;
    }

    @GetMapping("/favorites")
    public String favorites(Authentication auth, Model model) {
        model.addAttribute("cards", cardService.favorites(current.id(auth)));
        return "favorites";
    }

    private void fillForm(Model model, String pageTitle, String action) {
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("formAction", action);
        model.addAttribute("cardTypes", cardService.cardTypes());
        model.addAttribute("typedName", CardTypeNames.TYPED);
    }
}
