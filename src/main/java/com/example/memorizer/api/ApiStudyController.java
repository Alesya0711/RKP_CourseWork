package com.example.memorizer.api;

import com.example.memorizer.dto.AnswerResult;
import com.example.memorizer.dto.ApiStudyAnswerRequest;
import com.example.memorizer.dto.SessionSummary;
import com.example.memorizer.dto.StudyCard;
import com.example.memorizer.dto.StudyOverview;
import com.example.memorizer.service.StudyService;
import com.example.memorizer.service.StudySessionState;
import com.example.memorizer.web.CurrentUserResolver;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.Optional;

@Tag(
        name = "Обучение и повторение",
        description = "API для проведения тренировок с учебными карточками"
)
@RestController
@RequestMapping("/api/study")
@RequiredArgsConstructor
public class ApiStudyController {

    private static final String STATE = "apiStudyState";

    private final StudyService studyService;
    private final CurrentUserResolver currentUser;

    @Operation(
            summary = "Получение обзора обучения",
            description = "Возвращает количество новых карточек и карточек, доступных для повторения."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Обзор обучения успешно получен"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping("/overview")
    public StudyOverview overview(Authentication authentication) {
        Long userId = currentUser.id(authentication);
        return studyService.overview(userId);
    }

    @Operation(
            summary = "Начало тренировки",
            description = "Создаёт тренировочную сессию. При необходимости можно указать идентификатор конкретной колоды."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Тренировка начата, возвращена первая карточка"),
            @ApiResponse(responseCode = "204", description = "Нет карточек для тренировки"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "404", description = "Указанная колода не найдена")
    })
    @PostMapping("/start")
    public ResponseEntity<StudyCard> start(
            @Parameter(
                    description = "Идентификатор колоды для тренировки. Если не указан, используются доступные карточки пользователя.",
                    example = "1"
            )
            @RequestParam(required = false) Long deckId,
            HttpSession session,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);

        // При выборе конкретной колоды сбрасываем предыдущую тренировку.
        if (deckId != null) {
            session.removeAttribute(STATE);
        }

        if (session.getAttribute(STATE) == null) {
            Optional<StudySessionState> state = studyService.start(userId, deckId);

            if (state.isEmpty()) {
                return ResponseEntity.noContent().build();
            }

            session.setAttribute(STATE, state.get());
        }

        return currentCard(session);
    }

    @Operation(
            summary = "Получение текущей карточки",
            description = "Возвращает карточку, которую пользователь должен изучить в данный момент."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Текущая карточка успешно получена"),
            @ApiResponse(responseCode = "204", description = "Нет активной тренировки или карточки для показа"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping("/current")
    public ResponseEntity<StudyCard> currentCard(HttpSession session) {
        StudySessionState state =
                (StudySessionState) session.getAttribute(STATE);

        if (state == null || state.isExhausted()) {
            return ResponseEntity.noContent().build();
        }

        Optional<StudyCard> card = studyService.currentCard(state);

        return card.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @Operation(
            summary = "Отправка ответа на карточку",
            description = "Принимает ответ пользователя, оценивает результат и обновляет прогресс обучения."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Ответ обработан, возвращён результат проверки"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные ответа"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "409", description = "Нет активной тренировки или идентификатор карточки не совпадает с текущей")
    })
    @PostMapping("/answer")
    public ResponseEntity<AnswerResult> answer(
            @RequestBody ApiStudyAnswerRequest request,
            HttpSession session,
            Authentication authentication
    ) {
        StudySessionState state =
                (StudySessionState) session.getAttribute(STATE);

        if (state == null || request.getCardId() == null
                || !request.getCardId().equals(state.currentCardId())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        Long userId = currentUser.id(authentication);

        try {
            AnswerResult result = studyService.answer(
                    state,
                    userId,
                    request.getCardId(),
                    request.getGrade(),
                    request.getInput()
            );

            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @Operation(
            summary = "Завершение тренировки",
            description = "Завершает текущую тренировочную сессию и возвращает итоговую статистику."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Тренировка завершена, статистика сформирована"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "404", description = "Активная тренировка не найдена")
    })
    @PostMapping("/finish")
    public ResponseEntity<SessionSummary> finish(
            HttpSession session,
            Authentication authentication
    ) {
        StudySessionState state =
                (StudySessionState) session.getAttribute(STATE);

        if (state == null) {
            return ResponseEntity.notFound().build();
        }

        Long userId = currentUser.id(authentication);

        session.removeAttribute(STATE);

        SessionSummary summary = studyService.finish(state, userId);

        return ResponseEntity.ok(summary);
    }
}