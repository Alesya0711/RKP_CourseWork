package com.example.memorizer.api;

import com.example.memorizer.domain.enums.ConditionType;
import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.dto.AchievementAdminView;
import com.example.memorizer.dto.AchievementForm;
import com.example.memorizer.dto.ActivityRow;
import com.example.memorizer.dto.AdminUserView;
import com.example.memorizer.dto.CardTypeForm;
import com.example.memorizer.dto.CardTypeView;
import com.example.memorizer.dto.StatsFilter;
import com.example.memorizer.exception.BusinessRuleException;
import com.example.memorizer.exception.FormFieldException;
import com.example.memorizer.exception.ResourceNotFoundException;
import com.example.memorizer.service.AchievementAdminService;
import com.example.memorizer.service.AdminReportService;
import com.example.memorizer.service.AdminUserService;
import com.example.memorizer.service.CardTypeAdminService;
import com.example.memorizer.service.ReminderService;
import com.example.memorizer.service.StatsService;
import com.example.memorizer.service.UserService;
import com.example.memorizer.web.CurrentUserResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверяют REST-контроллеры панели администратора: формат ответов, вызовы сервисов,
 * проверку входных данных и единый формат ошибок. Права доступа (ROLE_ADMIN) задаёт SecurityConfig.
 */
class ApiAdminControllersTest {

    private static final Authentication ADMIN = new UsernamePasswordAuthenticationToken(
            "admin", "n/a", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

    private static MockMvc mvc(Object controller) {
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    // ---------------------------------------------------------------- Пользователи

    @Nested
    class Users {

        private final AdminUserService adminUserService = mock(AdminUserService.class);
        private final UserService userService = mock(UserService.class);
        private final CurrentUserResolver currentUser = mock(CurrentUserResolver.class);
        private MockMvc mvc;

        @BeforeEach
        void setUp() {
            mvc = mvc(new ApiAdminUserController(adminUserService, userService, currentUser));
            when(currentUser.id(any())).thenReturn(1L);
        }

        @Test
        void list_returnsUsers() throws Exception {
            when(adminUserService.users()).thenReturn(List.of(
                    new AdminUserView(5L, "anna", "anna@example.com", "ROLE_USER", false, true, 120, 3, null)));

            mvc.perform(get("/api/admin/users"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(5))
                    .andExpect(jsonPath("$[0].username").value("anna"))
                    .andExpect(jsonPath("$[0].role").value("ROLE_USER"))
                    .andExpect(jsonPath("$[0].admin").value(false))
                    .andExpect(jsonPath("$[0].active").value(true))
                    .andExpect(jsonPath("$[0].xpPoints").value(120));
        }

        @Test
        void block_passesTargetAndCurrentAdmin() throws Exception {
            mvc.perform(post("/api/admin/users/7/block").principal(ADMIN))
                    .andExpect(status().isNoContent());

            verify(adminUserService).setActive(7L, false, 1L);
        }

        @Test
        void unblock_activatesUser() throws Exception {
            mvc.perform(post("/api/admin/users/7/unblock").principal(ADMIN))
                    .andExpect(status().isNoContent());

            verify(adminUserService).setActive(7L, true, 1L);
        }

        @Test
        void blockSelf_returns400WithRuleMessage() throws Exception {
            doThrow(new BusinessRuleException("Нельзя заблокировать самого себя"))
                    .when(adminUserService).setActive(1L, false, 1L);

            mvc.perform(post("/api/admin/users/1/block").principal(ADMIN))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Нельзя заблокировать самого себя"));
        }

        @Test
        void unknownUser_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Пользователь не найден"))
                    .when(adminUserService).setActive(99L, false, 1L);

            mvc.perform(post("/api/admin/users/99/block").principal(ADMIN))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Пользователь не найден"));
        }

        @Test
        void changeRole_passesRoleFromBody() throws Exception {
            mvc.perform(post("/api/admin/users/7/role").principal(ADMIN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"role\":\"ROLE_ADMIN\"}"))
                    .andExpect(status().isNoContent());

            verify(adminUserService).changeRole(7L, Role.ROLE_ADMIN, 1L);
        }

        @Test
        void changeRole_unknownRole_returns400WithoutCallingService() throws Exception {
            mvc.perform(post("/api/admin/users/7/role").principal(ADMIN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"role\":\"ROLE_SUPERUSER\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Некорректный формат запроса"));

            verify(adminUserService, never()).changeRole(any(), any(), any());
        }

        @Test
        void changeRole_missingRole_returnsFieldError() throws Exception {
            mvc.perform(post("/api/admin/users/7/role").principal(ADMIN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("role"))
                    .andExpect(jsonPath("$.message").value("Выберите роль"));
        }

        @Test
        void changeRole_lastAdmin_returnsRuleMessage() throws Exception {
            doThrow(new BusinessRuleException("Нельзя лишить прав последнего администратора"))
                    .when(adminUserService).changeRole(7L, Role.ROLE_USER, 1L);

            mvc.perform(post("/api/admin/users/7/role").principal(ADMIN)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"role\":\"ROLE_USER\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Нельзя лишить прав последнего администратора"));
        }

        @Test
        void resetPassword_callsService() throws Exception {
            mvc.perform(post("/api/admin/users/7/reset-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"newPassword\":\"secret123\"}"))
                    .andExpect(status().isNoContent());

            verify(userService).resetPassword(7L, "secret123");
        }

        @Test
        void resetPassword_tooShort_isRejected() throws Exception {
            mvc.perform(post("/api/admin/users/7/reset-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"newPassword\":\"123\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("newPassword"))
                    .andExpect(jsonPath("$.message").value("Пароль должен содержать от 6 до 72 символов"));

            verify(userService, never()).resetPassword(any(), any());
        }

        @Test
        void resetPassword_blank_isRejected() throws Exception {
            mvc.perform(post("/api/admin/users/7/reset-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("newPassword"));

            verify(userService, never()).resetPassword(any(), any());
        }
    }

    // ---------------------------------------------------------------- Типы карточек

    @Nested
    class CardTypes {

        private final CardTypeAdminService service = mock(CardTypeAdminService.class);
        private MockMvc mvc;

        @BeforeEach
        void setUp() {
            mvc = mvc(new ApiAdminCardTypeController(service));
        }

        @Test
        void list_returnsTypesWithUsageAndProtection() throws Exception {
            when(service.list()).thenReturn(List.of(
                    new CardTypeView(1L, "Вопрос - ответ", 10L, true),
                    new CardTypeView(3L, "Определение", 0L, false)));

            mvc.perform(get("/api/admin/card-types"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("Вопрос - ответ"))
                    .andExpect(jsonPath("$[0].protectedType").value(true))
                    .andExpect(jsonPath("$[1].usage").value(0));
        }

        @Test
        void create_returns201AndPassesName() throws Exception {
            mvc.perform(post("/api/admin/card-types")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Определение\"}"))
                    .andExpect(status().isCreated());

            ArgumentCaptor<CardTypeForm> captor = ArgumentCaptor.forClass(CardTypeForm.class);
            verify(service).create(captor.capture());
            assertThat(captor.getValue().getName()).isEqualTo("Определение");
        }

        @Test
        void create_blankName_returnsFieldError() throws Exception {
            mvc.perform(post("/api/admin/card-types")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"  \"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("name"))
                    .andExpect(jsonPath("$.message").value("Введите название типа"));

            verify(service, never()).create(any());
        }

        @Test
        void create_tooLongName_isRejected() throws Exception {
            mvc.perform(post("/api/admin/card-types")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"" + "а".repeat(31) + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Название не длиннее 30 символов"));
        }

        @Test
        void create_duplicate_returnsFieldError() throws Exception {
            doThrow(new FormFieldException("name", "Тип с таким названием уже есть"))
                    .when(service).create(any());

            mvc.perform(post("/api/admin/card-types")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Определение\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("name"))
                    .andExpect(jsonPath("$.message").value("Тип с таким названием уже есть"));
        }

        @Test
        void rename_callsServiceWithId() throws Exception {
            mvc.perform(put("/api/admin/card-types/3")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Термин\"}"))
                    .andExpect(status().isNoContent());

            ArgumentCaptor<CardTypeForm> captor = ArgumentCaptor.forClass(CardTypeForm.class);
            verify(service).rename(org.mockito.ArgumentMatchers.eq(3L), captor.capture());
            assertThat(captor.getValue().getName()).isEqualTo("Термин");
        }

        @Test
        void rename_builtInType_returnsRuleMessage() throws Exception {
            doThrow(new BusinessRuleException("Встроенный тип нельзя переименовать"))
                    .when(service).rename(org.mockito.ArgumentMatchers.eq(1L), any());

            mvc.perform(put("/api/admin/card-types/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Другое\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Встроенный тип нельзя переименовать"));
        }

        @Test
        void delete_succeeds() throws Exception {
            mvc.perform(delete("/api/admin/card-types/3"))
                    .andExpect(status().isNoContent());

            verify(service).delete(3L);
        }

        @Test
        void delete_typeInUse_returnsRuleMessage() throws Exception {
            doThrow(new BusinessRuleException("Тип используется в карточках (4), удалить его нельзя"))
                    .when(service).delete(3L);

            mvc.perform(delete("/api/admin/card-types/3"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Тип используется в карточках (4), удалить его нельзя"));
        }

        @Test
        void delete_unknownType_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Тип карточки не найден")).when(service).delete(99L);

            mvc.perform(delete("/api/admin/card-types/99"))
                    .andExpect(status().isNotFound());
        }
    }

    // ---------------------------------------------------------------- Достижения

    @Nested
    class Achievements {

        private final AchievementAdminService service = mock(AchievementAdminService.class);
        private MockMvc mvc;

        private static final String VALID = """
                {"title":"Марафон","description":"30 дней подряд","iconUrl":null,
                 "conditionType":"STREAK","threshold":30}""";

        @BeforeEach
        void setUp() {
            mvc = mvc(new ApiAdminAchievementController(service));
        }

        @Test
        void list_returnsConditionAsEnumName() throws Exception {
            when(service.list()).thenReturn(List.of(
                    new AchievementAdminView(2L, "Марафон", "30 дней", null, ConditionType.STREAK, 30, 4L)));

            mvc.perform(get("/api/admin/achievements"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].title").value("Марафон"))
                    .andExpect(jsonPath("$[0].conditionType").value("STREAK"))
                    .andExpect(jsonPath("$[0].threshold").value(30))
                    .andExpect(jsonPath("$[0].earnedCount").value(4));
        }

        @Test
        void conditions_matchWebLabels() throws Exception {
            mvc.perform(get("/api/admin/achievements/conditions"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(ConditionType.values().length))
                    .andExpect(jsonPath("$[0].value").value("STREAK"))
                    .andExpect(jsonPath("$[0].label").value("Серия дней подряд"))
                    .andExpect(jsonPath("$[1].value").value("XP"))
                    .andExpect(jsonPath("$[1].label").value("Очки опыта (XP)"))
                    .andExpect(jsonPath("$[2].value").value("CARDS_REVIEWED"))
                    .andExpect(jsonPath("$[2].label").value("Число повторённых карточек"));
        }

        @Test
        void create_returns201AndMapsForm() throws Exception {
            mvc.perform(post("/api/admin/achievements")
                            .contentType(MediaType.APPLICATION_JSON).content(VALID))
                    .andExpect(status().isCreated());

            ArgumentCaptor<AchievementForm> captor = ArgumentCaptor.forClass(AchievementForm.class);
            verify(service).create(captor.capture());
            AchievementForm form = captor.getValue();
            assertThat(form.getTitle()).isEqualTo("Марафон");
            assertThat(form.getConditionType()).isEqualTo(ConditionType.STREAK);
            assertThat(form.getThreshold()).isEqualTo(30);
        }

        @Test
        void create_thresholdBelowOne_isRejected() throws Exception {
            mvc.perform(post("/api/admin/achievements")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"Марафон\",\"conditionType\":\"XP\",\"threshold\":0}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("threshold"))
                    .andExpect(jsonPath("$.message").value("Порог не меньше 1"));

            verify(service, never()).create(any());
        }

        @Test
        void create_missingCondition_isRejected() throws Exception {
            mvc.perform(post("/api/admin/achievements")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"Марафон\",\"threshold\":5}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("conditionType"))
                    .andExpect(jsonPath("$.message").value("Выберите условие"));
        }

        @Test
        void create_blankTitle_isRejected() throws Exception {
            mvc.perform(post("/api/admin/achievements")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\" \",\"conditionType\":\"XP\",\"threshold\":5}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.field").value("title"))
                    .andExpect(jsonPath("$.message").value("Введите название"));
        }

        @Test
        void create_unknownCondition_isRejectedAsBadRequest() throws Exception {
            mvc.perform(post("/api/admin/achievements")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"A\",\"conditionType\":\"MAGIC\",\"threshold\":5}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Некорректный формат запроса"));
        }

        @Test
        void update_callsServiceWithId() throws Exception {
            mvc.perform(put("/api/admin/achievements/2")
                            .contentType(MediaType.APPLICATION_JSON).content(VALID))
                    .andExpect(status().isNoContent());

            verify(service).update(org.mockito.ArgumentMatchers.eq(2L), any(AchievementForm.class));
        }

        @Test
        void update_unknownAchievement_returns404() throws Exception {
            doThrow(new ResourceNotFoundException("Достижение не найдено"))
                    .when(service).update(org.mockito.ArgumentMatchers.eq(99L), any());

            mvc.perform(put("/api/admin/achievements/99")
                            .contentType(MediaType.APPLICATION_JSON).content(VALID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Достижение не найдено"));
        }

        @Test
        void delete_succeeds() throws Exception {
            mvc.perform(delete("/api/admin/achievements/2"))
                    .andExpect(status().isNoContent());

            verify(service).delete(2L);
        }
    }

    // ---------------------------------------------------------------- Отчёты

    @Nested
    class Reports {

        private final StatsService statsService = mock(StatsService.class);
        private final AdminReportService adminReportService = mock(AdminReportService.class);
        private MockMvc mvc;

        @BeforeEach
        void setUp() {
            mvc = mvc(new ApiAdminReportController(statsService, adminReportService));
            // Нормализация возвращает фильтр как есть
            when(statsService.normalize(any())).thenAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        void report_usesPeriodFromQueryAndReturnsRows() throws Exception {
            when(adminReportService.activity(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 10)))
                    .thenReturn(List.of(new ActivityRow("anna", "anna@example.com", "ROLE_USER", true,
                            4L, 40L, 30L, 75, 120, 3, null)));

            mvc.perform(get("/api/admin/reports?from=2026-11-01&to=2026-11-10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rows.length()").value(1))
                    .andExpect(jsonPath("$.rows[0].username").value("anna"))
                    .andExpect(jsonPath("$.rows[0].reviews").value(40))
                    .andExpect(jsonPath("$.rows[0].accuracy").value(75))
                    .andExpect(jsonPath("$.rows[0].sessions").value(4));

            ArgumentCaptor<StatsFilter> captor = ArgumentCaptor.forClass(StatsFilter.class);
            verify(statsService).normalize(captor.capture());
            assertThat(captor.getValue().getFrom()).isEqualTo(LocalDate.of(2026, 11, 1));
            assertThat(captor.getValue().getTo()).isEqualTo(LocalDate.of(2026, 11, 10));
        }

        @Test
        void report_withoutParameters_delegatesDefaultsToService() throws Exception {
            StatsFilter defaults = new StatsFilter();
            defaults.setFrom(LocalDate.of(2026, 10, 29));
            defaults.setTo(LocalDate.of(2026, 11, 27));
            when(statsService.normalize(any())).thenReturn(defaults);
            when(adminReportService.activity(LocalDate.of(2026, 10, 29), LocalDate.of(2026, 11, 27)))
                    .thenReturn(List.of());

            mvc.perform(get("/api/admin/reports"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.rows.length()").value(0));

            verify(adminReportService).activity(LocalDate.of(2026, 10, 29), LocalDate.of(2026, 11, 27));
        }
    }

    // ---------------------------------------------------------------- Напоминания

    @Nested
    class Reminders {

        private final ReminderService reminderService = mock(ReminderService.class);
        private final Clock clock = Clock.fixed(Instant.parse("2026-11-27T09:05:30Z"), ZoneOffset.UTC);

        @Test
        void status_showsEnabledIntervalAndServerTime() throws Exception {
            MockMvc mvc = mvc(new ApiAdminReminderController(reminderService, clock, true, 300_000L));

            mvc.perform(get("/api/admin/reminders"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.enabled").value(true))
                    .andExpect(jsonPath("$.intervalMinutes").value(5))
                    .andExpect(jsonPath("$.nowUtc").value("09:05"));
        }

        @Test
        void status_intervalShorterThanMinute_isShownAsOneMinute() throws Exception {
            MockMvc mvc = mvc(new ApiAdminReminderController(reminderService, clock, false, 30_000L));

            mvc.perform(get("/api/admin/reminders"))
                    .andExpect(jsonPath("$.enabled").value(false))
                    .andExpect(jsonPath("$.intervalMinutes").value(1));
        }

        @Test
        void run_returnsNumberOfSentLetters() throws Exception {
            when(reminderService.sendDueReminders()).thenReturn(3);
            MockMvc mvc = mvc(new ApiAdminReminderController(reminderService, clock, true, 300_000L));

            mvc.perform(post("/api/admin/reminders/run"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.sent").value(3));

            verify(reminderService).sendDueReminders();
        }
    }
}
