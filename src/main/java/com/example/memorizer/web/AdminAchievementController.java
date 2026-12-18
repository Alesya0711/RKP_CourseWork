package com.example.memorizer.web;

import com.example.memorizer.domain.enums.ConditionType;
import com.example.memorizer.dto.AchievementForm;
import com.example.memorizer.service.AchievementAdminService;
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

/** Справочник достижений. */
@Controller
@RequestMapping("/admin/achievements")
@RequiredArgsConstructor
public class AdminAchievementController {

    private final AchievementAdminService service;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("achievements", service.list());
        model.addAttribute("conditionLabels", ConditionLabels.LABELS);
        return "admin-achievements";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("form", new AchievementForm());
        fill(model, "Новое достижение", "/admin/achievements");
        return "admin-achievement-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") AchievementForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            fill(model, "Новое достижение", "/admin/achievements");
            return "admin-achievement-form";
        }
        service.create(form);
        redirect.addFlashAttribute("message", "Достижение добавлено");
        return "redirect:/admin/achievements";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", service.getForEdit(id));
        fill(model, "Редактирование достижения", "/admin/achievements/" + id + "/edit");
        return "admin-achievement-form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") AchievementForm form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            fill(model, "Редактирование достижения", "/admin/achievements/" + id + "/edit");
            return "admin-achievement-form";
        }
        service.update(id, form);
        redirect.addFlashAttribute("message", "Изменения сохранены");
        return "redirect:/admin/achievements";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        service.delete(id);
        redirect.addFlashAttribute("message", "Достижение удалено");
        return "redirect:/admin/achievements";
    }

    private void fill(Model model, String pageTitle, String action) {
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("formAction", action);
        model.addAttribute("conditionTypes", ConditionType.values());
        model.addAttribute("conditionLabels", ConditionLabels.LABELS);
    }
}
