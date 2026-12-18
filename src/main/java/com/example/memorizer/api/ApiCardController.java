package com.example.memorizer.api;

import com.example.memorizer.dto.CardForm;
import com.example.memorizer.dto.CardTypeView;
import com.example.memorizer.dto.CardView;
import com.example.memorizer.service.CardService;
import com.example.memorizer.service.CardTypeAdminService;
import com.example.memorizer.web.CurrentUserResolver;
import jakarta.validation.Valid;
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

import java.util.List;

/**
 * REST-контроллер для управления учебными карточками.
 * Обеспечивает получение, создание, редактирование и удаление карточек,
 * а также работу со списком избранного.
 */
@Tag(
        name = "Учебные карточки",
        description = "Получение, создание, редактирование, удаление карточек и управление избранным"
)
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiCardController {

    private final CardService cardService;
    private final CardTypeAdminService cardTypeAdminService;
    private final CurrentUserResolver currentUser;

    /**
     * Возвращает карточки указанной колоды.
     *
     * @param deckId идентификатор колоды
     * @param authentication данные текущего пользователя
     * @return список карточек колоды
     */
    @Operation(
            summary = "Получение карточек колоды",
            description = "Возвращает карточки выбранной колоды с учётом прав текущего пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список карточек успешно получен"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет доступа к колоде"),
            @ApiResponse(responseCode = "404", description = "Колода не найдена")
    })
    @GetMapping("/decks/{deckId}/cards")
    public List<CardView> cardsOfDeck(
            @PathVariable Long deckId,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        return cardService.cardsOfDeck(deckId, userId);
    }

    /**
     * Возвращает список карточек, добавленных текущим пользователем в избранное.
     *
     * @param authentication данные текущего пользователя
     * @return список избранных карточек
     */
    @Operation(
            summary = "Получение избранных карточек",
            description = "Возвращает все карточки, добавленные текущим пользователем в избранное."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список избранного получен"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping("/cards/favorites")
    public List<CardView> favorites(Authentication authentication) {
        Long userId = currentUser.id(authentication);
        return cardService.favorites(userId);
    }

    /**
     * Возвращает доступные типы учебных карточек.
     *
     * @return список типов карточек
     */
    @Operation(
            summary = "Получение типов карточек",
            description = "Возвращает перечень типов карточек, доступных для создания и редактирования."
    )
    @ApiResponse(responseCode = "200", description = "Список типов карточек получен")
    @GetMapping("/cards/types")
    public List<CardTypeView> cardTypes() {
        return cardTypeAdminService.list();
    }

    /**
     * Создаёт новую карточку в указанной колоде.
     *
     * @param deckId идентификатор колоды
     * @param form данные создаваемой карточки
     * @param authentication данные текущего пользователя
     * @return созданная карточка
     */
    @Operation(
            summary = "Создание карточки",
            description = "Создаёт новую учебную карточку в выбранной колоде."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Карточка успешно создана"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные карточки"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав для создания карточки"),
            @ApiResponse(responseCode = "404", description = "Колода не найдена")
    })
    @PostMapping("/decks/{deckId}/cards")
    public ResponseEntity<CardView> createCard(
            @Parameter(description = "Идентификатор колоды", example = "1")
            @PathVariable Long deckId,
            @Valid @RequestBody CardForm form,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        boolean admin = currentUser.isAdmin(authentication);

        Long cardId = cardService.create(deckId, form, userId, admin);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(cardService.view(cardId, userId));
    }

    /**
     * Возвращает данные карточки для заполнения формы редактирования.
     *
     * @param id идентификатор карточки
     * @param authentication данные текущего пользователя
     * @return данные карточки
     */
    @Operation(
            summary = "Получение карточки для редактирования",
            description = "Возвращает данные карточки с учётом прав текущего пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Данные карточки получены"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет прав на редактирование карточки"),
            @ApiResponse(responseCode = "404", description = "Карточка не найдена")
    })
    @GetMapping("/cards/{id}/edit")
    public CardForm getForEdit(
            @Parameter(description = "Идентификатор карточки", example = "1")
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        boolean admin = currentUser.isAdmin(authentication);

        return cardService.getForEdit(id, userId, admin);
    }

    /**
     * Обновляет данные существующей карточки.
     *
     * @param id идентификатор карточки
     * @param form новые данные карточки
     * @param authentication данные текущего пользователя
     * @return обновлённая карточка
     */
    @Operation(
            summary = "Редактирование карточки",
            description = "Изменяет содержимое существующей карточки."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Карточка успешно обновлена"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные карточки"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет прав на редактирование карточки"),
            @ApiResponse(responseCode = "404", description = "Карточка не найдена")
    })
    @PutMapping("/cards/{id}")
    public CardView updateCard(
            @Parameter(description = "Идентификатор карточки", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody CardForm form,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        boolean admin = currentUser.isAdmin(authentication);

        cardService.update(id, form, userId, admin);

        return cardService.view(id, userId);
    }

    /**
     * Удаляет карточку.
     *
     * @param id идентификатор карточки
     * @param authentication данные текущего пользователя
     * @return ответ без тела с кодом 204
     */
    @Operation(
            summary = "Удаление карточки",
            description = "Удаляет выбранную карточку с учётом прав текущего пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Карточка успешно удалена"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет прав на удаление карточки"),
            @ApiResponse(responseCode = "404", description = "Карточка не найдена")
    })
    @DeleteMapping("/cards/{id}")
    public ResponseEntity<Void> deleteCard(
            @Parameter(description = "Идентификатор карточки", example = "1")
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        boolean admin = currentUser.isAdmin(authentication);

        cardService.delete(id, userId, admin);

        return ResponseEntity.noContent().build();
    }

    /**
     * Изменяет состояние избранного для указанной карточки.
     *
     * @param id идентификатор карточки
     * @param authentication данные текущего пользователя
     * @return ответ без тела с кодом 200
     */
    @Operation(
            summary = "Изменение избранного",
            description = "Переключает состояние избранного: добавляет карточку в избранное или удаляет из него."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Состояние избранного изменено"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "404", description = "Карточка не найдена")
    })
    @PostMapping("/cards/{id}/favorite")
    public ResponseEntity<Void> toggleFavorite(
            @Parameter(description = "Идентификатор карточки", example = "1")
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);

        cardService.toggleFavorite(id, userId);

        return ResponseEntity.ok().build();
    }
}