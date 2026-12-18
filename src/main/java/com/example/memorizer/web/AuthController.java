package com.example.memorizer.web;

import com.example.memorizer.dto.RegistrationForm;
import com.example.memorizer.exception.RegistrationException;
import com.example.memorizer.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Objects;

/**
 * Контроллер страниц аутентификации и регистрации пользователей.
 * Обрабатывает запросы на отображение форм входа и регистрации,
 * а также регистрацию новых пользователей.
 */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /**
     * Отображает страницу входа пользователя.
     *
     * @return имя HTML-шаблона страницы входа
     */
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /**
     * Отображает страницу регистрации.
     * Если форма регистрации отсутствует в модели,
     * создаёт новый объект RegistrationForm.
     *
     * @param model модель для передачи данных в представление
     * @return имя HTML-шаблона страницы регистрации
     */
    @GetMapping("/register")
    public String showRegistrationPage(Model model) {
        // Если объекта еще нет в модели, создаем пустой
        if (!model.containsAttribute("registrationForm")) {
            model.addAttribute("registrationForm", new RegistrationForm());
        }
        return "register";
    }

    /**
     * Обрабатывает отправку формы регистрации.
     * Проверяет корректность введённых данных и создаёт пользователя.
     *
     * @param form данные формы регистрации
     * @param result объект для хранения результатов проверки
     * @return имя представления или перенаправление на страницу входа
     */
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registrationForm") RegistrationForm form, BindingResult result) {
        if (!result.hasFieldErrors("confirmPassword")
                && !Objects.equals(form.getPassword(), form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Пароли не совпадают");
        }
        if (result.hasErrors()) {
            return "register";
        }
        try {
            userService.register(form);
        } catch (RegistrationException e) {
            result.rejectValue(e.getField(), "duplicate", e.getMessage());
            return "register";
        }
        return "redirect:/login?registered";
    }
}
