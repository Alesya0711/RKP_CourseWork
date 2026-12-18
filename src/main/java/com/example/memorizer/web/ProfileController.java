package com.example.memorizer.web;

import com.example.memorizer.dto.ProfileForm;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.service.ProfileService;
import com.example.memorizer.service.ReminderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Профиль: статистика, достижения и настройки. */
@Controller
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;
    private final ReminderService reminderService;
    private final CurrentUserResolver current;

    @GetMapping("/profile")
    public String profile(Authentication auth, Model model) {
        Long userId = current.id(auth);
        model.addAttribute("profile", profileService.view(userId));
        model.addAttribute("form", profileService.getForm(userId));
        return "profile";
    }

    @PostMapping("/profile")
    public String update(@Valid @ModelAttribute("form") ProfileForm form, BindingResult result,
                         Authentication auth, Model model, RedirectAttributes redirect) {
        Long userId = current.id(auth);
        if (!result.hasErrors()) {
            try {
                profileService.update(userId, form);
                redirect.addFlashAttribute("message", "Настройки сохранены");
                return "redirect:/profile";
            } catch (FormFieldException e) {
                result.rejectValue(e.getField(), "invalid", e.getMessage());
            }
        }
        model.addAttribute("profile", profileService.view(userId));
        return "profile";
    }

    /** Отправляет тестовое письмо на почту пользователя, чтобы проверить настройки напоминаний. */
    @PostMapping("/profile/test-reminder")
    public String testReminder(Authentication auth, RedirectAttributes redirect) {
        try {
            reminderService.sendTestReminder(current.id(auth));
            redirect.addFlashAttribute("message", "Тестовое письмо отправлено на ваш e-mail");
        } catch (MailException e) {
            redirect.addFlashAttribute("error", "Не удалось отправить письмо: проверьте настройки почтового сервера");
        }
        return "redirect:/profile";
    }
}
