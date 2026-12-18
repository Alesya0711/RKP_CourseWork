package com.example.memorizer.security;

import com.example.memorizer.domain.entity.User;
import com.example.memorizer.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Применяет изменения, сделанные администратором, сразу, а не при следующем входе:
 * если пользователя заблокировали или изменили его роль, текущая сессия завершается.
 */
public class ActiveUserFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;

    public ActiveUserFilter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            String reason = checkUser(authentication);
            if (reason != null) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                if (request.getRequestURI().startsWith(request.getContextPath() + "/api/")) {
                    // REST API: сообщаем клиенту о завершении сессии кодом 401, а не редиректом
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    String message = "blocked".equals(reason)
                            ? "Учётная запись заблокирована"
                            : "Права изменились, войдите заново";
                    response.getWriter().write("{\"message\":\"" + message + "\"}");
                    return;
                }
                response.sendRedirect(request.getContextPath() + "/login?" + reason);
                return;
            }
        }
        chain.doFilter(request, response);
    }

    /** @return причина завершения сессии («blocked» или «relogin») либо null, если всё в порядке */
    private String checkUser(Authentication authentication) {
        Optional<User> user = userRepository.findByUsername(authentication.getName());
        if (user.isEmpty() || !user.get().isActive()) {
            return "blocked";
        }
        String expected = user.get().getRole().name();
        boolean roleMatches = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(expected));
        return roleMatches ? null : "relogin";
    }
}
