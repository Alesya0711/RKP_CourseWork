package com.example.memorizer.security;

import com.example.memorizer.domain.entity.User;
import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ActiveUserFilterTest {

    private UserRepository userRepository;
    private ActiveUserFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain chain;
    private MockHttpSession session;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        filter = new ActiveUserFilter(userRepository);
        request = new MockHttpServletRequest("GET", "/decks");
        session = new MockHttpSession();
        request.setSession(session);
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private User user(boolean active, Role role) {
        User u = new User();
        u.setUsername("anna");
        u.setActive(active);
        u.setRole(role);
        return u;
    }

    private void login(String authority) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken
                .authenticated("anna", null, List.of(new SimpleGrantedAuthority(authority))));
    }

    @Test
    void activeUserWithSameRole_passesThrough() throws Exception {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user(true, Role.ROLE_USER)));
        login("ROLE_USER");

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(response.getRedirectedUrl()).isNull();
        assertThat(session.isInvalid()).isFalse();
    }

    @Test
    void blockedUser_isLoggedOutAndRedirected() throws Exception {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user(false, Role.ROLE_USER)));
        login("ROLE_USER");

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNull();
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?blocked");
        assertThat(session.isInvalid()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void deletedUser_isTreatedAsBlocked() throws Exception {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.empty());
        login("ROLE_USER");

        filter.doFilter(request, response, chain);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?blocked");
    }

    @Test
    void changedRole_forcesNewLogin() throws Exception {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user(true, Role.ROLE_ADMIN)));
        login("ROLE_USER");

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNull();
        assertThat(response.getRedirectedUrl()).isEqualTo("/login?relogin");
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void anonymousRequest_passesThroughWithoutDatabaseLookup() throws Exception {
        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(response.getRedirectedUrl()).isNull();
    }

    // ---------- Запросы REST API: вместо редиректа на страницу входа приходит 401 в JSON ----------

    private void useApiRequest() {
        request = new MockHttpServletRequest("GET", "/api/decks");
        request.setSession(session);
    }

    @Test
    void blockedUser_onApiRequest_gets401JsonInsteadOfRedirect() throws Exception {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user(false, Role.ROLE_USER)));
        login("ROLE_USER");
        useApiRequest();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNull();
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getRedirectedUrl()).isNull();
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo("{\"message\":\"Учётная запись заблокирована\"}");
        assertThat(session.isInvalid()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void changedRole_onApiRequest_gets401JsonAskingToLoginAgain() throws Exception {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user(true, Role.ROLE_ADMIN)));
        login("ROLE_USER");
        useApiRequest();

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString(StandardCharsets.UTF_8))
                .isEqualTo("{\"message\":\"Права изменились, войдите заново\"}");
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void activeUser_onApiRequest_passesThrough() throws Exception {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user(true, Role.ROLE_USER)));
        login("ROLE_USER");
        useApiRequest();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }
}
