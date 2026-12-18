
package com.example.memorizer.api;

import com.example.memorizer.dto.DeckForm;
import com.example.memorizer.dto.DeckView;
import com.example.memorizer.service.DeckService;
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
 * REST-контроллер для управления учебными колодами.
 * Обеспечивает получение, создание, редактирование и удаление колод,
 * а также подписку пользователей на публичные колоды.
 */
@Tag(
        name = "Учебные колоды",
        description = "Управление личными и публичными колодами, подписками пользователей"
)
@RestController
@RequestMapping("/api/decks")
@RequiredArgsConstructor
public class ApiDeckController {

    private final DeckService deckService;
    private final CurrentUserResolver currentUser;

    /**
     * Возвращает личные колоды пользователя и колоды, на которые он подписан.
     *
     * @param authentication данные текущего пользователя
     * @return список доступных пользователю колод
     */
    @Operation(
            summary = "Получение своих колод",
            description = "Возвращает личные колоды пользователя и публичные колоды, на которые он подписан."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список колод успешно получен"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping
    public List<DeckView> myDecks(Authentication authentication) {
        Long userId = currentUser.id(authentication);
        return deckService.myDecks(userId);
    }

    /**
     * Возвращает каталог публичных колод.
     *
     * @param authentication данные текущего пользователя
     * @return список публичных колод
     */
    @Operation(
            summary = "Получение публичного каталога",
            description = "Возвращает список публичных колод, доступных для просмотра и подписки."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Каталог успешно получен"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован")
    })
    @GetMapping("/public")
    public List<DeckView> publicDecks(Authentication authentication) {
        Long userId = currentUser.id(authentication);
        return deckService.publicDecks(userId);
    }

    /**
     * Возвращает информацию о выбранной колоде.
     *
     * @param id идентификатор колоды
     * @param authentication данные текущего пользователя
     * @return информация о колоде
     */
    @Operation(
            summary = "Просмотр колоды",
            description = "Возвращает подробную информацию о колоде с учётом прав текущего пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Информация о колоде получена"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет доступа к колоде"),
            @ApiResponse(responseCode = "404", description = "Колода не найдена")
    })
    @GetMapping("/{id}")
    public DeckView getDeck(
            @Parameter(description = "Идентификатор колоды", example = "1")
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        return deckService.getDeckView(id, userId);
    }

    /**
     * Создаёт новую учебную колоду.
     *
     * @param form данные создаваемой колоды
     * @param authentication данные текущего пользователя
     * @return созданная колода
     */
    @Operation(
            summary = "Создание колоды",
            description = "Создаёт новую колоду с учётом роли и прав текущего пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Колода успешно создана"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные колоды"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Недостаточно прав для создания колоды")
    })
    @PostMapping
    public ResponseEntity<DeckView> createDeck(
            @Valid @RequestBody DeckForm form,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        boolean admin = currentUser.isAdmin(authentication);

        var deck = deckService.create(form, userId, admin);

        DeckView result = deckService.getDeckView(deck.getId(), userId);

        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    /**
     * Изменяет данные существующей колоды.
     *
     * @param id идентификатор колоды
     * @param form новые данные колоды
     * @param authentication данные текущего пользователя
     * @return обновлённая информация о колоде
     */
    @Operation(
            summary = "Редактирование колоды",
            description = "Обновляет название, описание и другие параметры колоды с учётом прав пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Колода успешно обновлена"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные колоды"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет прав на редактирование колоды"),
            @ApiResponse(responseCode = "404", description = "Колода не найдена")
    })
    @PutMapping("/{id}")
    public DeckView updateDeck(
            @PathVariable Long id,
            @Valid @RequestBody DeckForm form,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        boolean admin = currentUser.isAdmin(authentication);

        deckService.update(id, form, userId, admin);

        return deckService.getDeckView(id, userId);
    }

    /**
     * Удаляет выбранную колоду.
     *
     * @param id идентификатор колоды
     * @param authentication данные текущего пользователя
     * @return ответ без тела с кодом 204
     */
    @Operation(
            summary = "Удаление колоды",
            description = "Удаляет колоду с учётом прав текущего пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Колода успешно удалена"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Нет прав на удаление колоды"),
            @ApiResponse(responseCode = "404", description = "Колода не найдена")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDeck(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);
        boolean admin = currentUser.isAdmin(authentication);

        deckService.delete(id, userId, admin);

        return ResponseEntity.noContent().build();
    }

    /**
     * Оформляет подписку пользователя на публичную колоду.
     *
     * @param id идентификатор колоды
     * @param authentication данные текущего пользователя
     * @return ответ без тела с кодом 200
     */
    @Operation(
            summary = "Подписка на колоду",
            description = "Добавляет публичную колоду в список колод, доступных текущему пользователю."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Подписка успешно оформлена"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "403", description = "Подписка на колоду недоступна"),
            @ApiResponse(responseCode = "404", description = "Колода не найдена")
    })
    @PostMapping("/{id}/subscribe")
    public ResponseEntity<Void> subscribe(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);

        deckService.subscribe(id, userId);

        return ResponseEntity.ok().build();
    }

    /**
     * Отменяет подписку пользователя на колоду.
     *
     * @param id идентификатор колоды
     * @param authentication данные текущего пользователя
     * @return ответ без тела с кодом 204
     */
    @Operation(
            summary = "Отписка от колоды",
            description = "Удаляет колоду из списка подписок текущего пользователя."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Подписка успешно отменена"),
            @ApiResponse(responseCode = "401", description = "Пользователь не авторизован"),
            @ApiResponse(responseCode = "404", description = "Колода не найдена")
    })
    @DeleteMapping("/{id}/subscribe")
    public ResponseEntity<Void> unsubscribe(
            @PathVariable Long id,
            Authentication authentication
    ) {
        Long userId = currentUser.id(authentication);

        deckService.unsubscribe(userId, id);

        return ResponseEntity.noContent().build();
    }
}
