package com.example.memorizer.web;

import com.example.memorizer.service.ReminderService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

/** Управление рассылкой напоминаний (только для администратора). */
@Controller
@RequestMapping("/admin/reminders")
public class AdminReminderController {

    private final ReminderService reminderService;
    private final Clock clock;
    private final boolean enabled;
    private final long intervalMs;

    public AdminReminderController(ReminderService reminderService, Clock clock,
                                   @Value("${app.reminders.enabled:false}") boolean enabled,
                                   @Value("${app.reminders.check-interval-ms:300000}") long intervalMs) {
        this.reminderService = reminderService;
        this.clock = clock;
        this.enabled = enabled;
        this.intervalMs = intervalMs;
    }

    @GetMapping
    public String page(Model model) {
        model.addAttribute("enabled", enabled);
        model.addAttribute("intervalMinutes", Math.max(1, intervalMs / 60000));
        model.addAttribute("nowUtc", LocalTime.ofInstant(clock.instant(), ZoneOffset.UTC).truncatedTo(ChronoUnit.MINUTES));
        return "admin-reminders";
    }

    @PostMapping("/run")
    public String run(RedirectAttributes redirect) {
        int sent = reminderService.sendDueReminders();
        redirect.addFlashAttribute("message", "Рассылка выполнена. Отправлено писем: " + sent);
        return "redirect:/admin/reminders";
    }
}
