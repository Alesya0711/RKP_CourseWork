package com.example.memorizer.web;

import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.service.AdminUserService;
import com.example.memorizer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Управление пользователями: блокировка, разблокировка, смена роли. */
@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final CurrentUserResolver current;
    private final UserService userService;

    @GetMapping
    public String list(Authentication auth, Model model) {
        model.addAttribute("users", adminUserService.users());
        model.addAttribute("currentUserId", current.id(auth));
        return "admin-users";
    }

    @PostMapping("/{id}/block")
    public String block(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        return change(redirect, () -> adminUserService.setActive(id, false, current.id(auth)),
                "Пользователь заблокирован");
    }

    @PostMapping("/{id}/unblock")
    public String unblock(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        return change(redirect, () -> adminUserService.setActive(id, true, current.id(auth)),
                "Пользователь разблокирован");
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam Role role,
                             Authentication auth, RedirectAttributes redirect) {
        return change(redirect, () -> adminUserService.changeRole(id, role, current.id(auth)),
                "Роль изменена");
    }

    @PostMapping("/{id}/reset-password")
    public String resetUserPassword(@PathVariable("id") Long userId,
                                    @RequestParam("newPassword") String newPassword,
                                    RedirectAttributes attributes) {
        try {
            userService.resetPassword(userId, newPassword);
            attributes.addFlashAttribute("message", "Пароль пользователя успешно изменен");
        } catch (Exception e) {
            attributes.addFlashAttribute("error", "Ошибка при смене пароля: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    private String change(RedirectAttributes redirect, Runnable action, String successMessage) {
        try {
            action.run();
            redirect.addFlashAttribute("message", successMessage);
        } catch (BusinessRuleException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/users";
    }
}
