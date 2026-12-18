package com.example.memorizer.web;

import com.example.memorizer.dto.AnswerResult;
import com.example.memorizer.dto.SessionSummary;
import com.example.memorizer.dto.StudyCard;
import com.example.memorizer.service.AnswerGrade;
import com.example.memorizer.service.StudyService;
import com.example.memorizer.service.StudySessionState;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/** Сессия повторения: старт, показ карточек, приём ответов, итоги. */
@Controller
@RequestMapping("/study")
@RequiredArgsConstructor
public class StudyController {

    private static final String STATE = "studyState";

    private final StudyService studyService;
    private final CurrentUserResolver current;

    @GetMapping
    public String index(HttpSession session, Authentication auth, Model model, RedirectAttributes redirect) {
        Long userId = current.id(auth);
        StudySessionState state = (StudySessionState) session.getAttribute(STATE);
        if (state == null) {
            model.addAttribute("overview", studyService.overview(userId));
            return "study-start";
        }
        Optional<StudyCard> card = studyService.currentCard(state);
        if (card.isEmpty()) {
            return finish(session, userId, redirect);
        }
        model.addAttribute("card", card.get());
        return "study-card";
    }

    @PostMapping("/start")
    public String start(
            @RequestParam(value = "deckId", required = false) Long deckId,
            HttpSession session,
            Authentication auth,
            RedirectAttributes redirect) {

        // Если пользователь запускает конкретную колоду, сбрасываем старую зависшую сессию
        if (deckId != null) {
            session.removeAttribute(STATE);
        }

        if (session.getAttribute(STATE) == null) {
            // Передаем оба параметра: ID пользователя (из auth) и ID колоды
            Optional<StudySessionState> state = studyService.start(current.id(auth), deckId);

            if (state.isEmpty()) {
                redirect.addFlashAttribute("message", "В этой колоде нет карточек для повторения");
                return "redirect:/study";
            }
            session.setAttribute(STATE, state.get());
        }

        return "redirect:/study";
    }

    @PostMapping("/answer")
    public String answer(@RequestParam Long cardId,
                         @RequestParam(required = false) AnswerGrade grade,
                         @RequestParam(required = false) String input,
                         HttpSession session, Authentication auth, RedirectAttributes redirect) {
        StudySessionState state = (StudySessionState) session.getAttribute(STATE);
        if (state == null || !cardId.equals(state.currentCardId())) {
            return "redirect:/study";   // устаревший запрос (например, повторная отправка формы)
        }
        Long userId = current.id(auth);
        AnswerResult result;
        try {
            result = studyService.answer(state, userId, cardId, grade, input);
        } catch (IllegalArgumentException e) {
            return "redirect:/study";   // для обычной карточки не выбрана оценка
        }

        redirect.addFlashAttribute("lastResultOk", result.isCorrect());
        redirect.addFlashAttribute("lastResultText", describe(result));
        if (state.isExhausted()) {
            return finish(session, userId, redirect);
        }
        return "redirect:/study";
    }

    @PostMapping("/finish")
    public String finishEarly(HttpSession session, Authentication auth, RedirectAttributes redirect) {
        if (session.getAttribute(STATE) == null) {
            return "redirect:/study";
        }
        return finish(session, current.id(auth), redirect);
    }

    @GetMapping("/summary")
    public String summary(Model model) {
        if (!model.containsAttribute("summary")) {
            return "redirect:/study";
        }
        return "study-summary";
    }

    private String finish(HttpSession session, Long userId, RedirectAttributes redirect) {
        StudySessionState state = (StudySessionState) session.getAttribute(STATE);
        session.removeAttribute(STATE);
        SessionSummary summary = studyService.finish(state, userId);
        redirect.addFlashAttribute("summary", summary);
        return "redirect:/study/summary";
    }

    private String describe(AnswerResult result) {
        if (result.isTyped()) {
            return result.isCorrect()
                    ? "Верно! Следующий показ через " + result.getNextIntervalText()
                    : "Неверно. Правильный ответ: " + result.getCorrectAnswer();
        }
        return "Оценка сохранена. Следующий показ через " + result.getNextIntervalText();
    }
}
