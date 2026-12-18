package com.example.memorizer.web;

import com.example.memorizer.dto.CardTypeForm;
import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.service.CardTypeAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Справочник типов карточек. */
@Controller
@RequestMapping("/admin/card-types")
@RequiredArgsConstructor
public class AdminCardTypeController {

    private final CardTypeAdminService service;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("types", service.list());
        return "admin-card-types";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new CardTypeForm());
        fill(model, "Новый тип карточки", "/admin/card-types");
        return "admin-card-type-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CardTypeForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                service.create(form);
                redirect.addFlashAttribute("message", "Тип добавлен");
                return "redirect:/admin/card-types";
            } catch (FormFieldException e) {
                result.rejectValue(e.getField(), "invalid", e.getMessage());
            }
        }
        fill(model, "Новый тип карточки", "/admin/card-types");
        return "admin-card-type-form";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", service.getForEdit(id));
        fill(model, "Редактирование типа карточки", "/admin/card-types/" + id + "/edit");
        return "admin-card-type-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") CardTypeForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                service.rename(id, form);
                redirect.addFlashAttribute("message", "Изменения сохранены");
                return "redirect:/admin/card-types";
            } catch (FormFieldException e) {
                result.rejectValue(e.getField(), "invalid", e.getMessage());
            } catch (BusinessRuleException e) {
                redirect.addFlashAttribute("error", e.getMessage());
                return "redirect:/admin/card-types";
            }
        }
        fill(model, "Редактирование типа карточки", "/admin/card-types/" + id + "/edit");
        return "admin-card-type-form";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            service.delete(id);
            redirect.addFlashAttribute("message", "Тип удалён");
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/card-types";
    }

    private void fill(Model model, String pageTitle, String action) {
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("formAction", action);
    }
}
