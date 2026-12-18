package com.example.memorizer.config;

import com.example.memorizer.domain.enums.Role;
import com.example.memorizer.repository.UserRepository;
import com.example.memorizer.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** При первом запуске создаёт администратора */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserService userService;

    @Value("${app.admin.username:admin}")
    private String username;

    @Value("${app.admin.password:admin123}")
    private String password;

    @Value("${app.admin.email:admin@memorizer.local}")
    private String email;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername(username)) {
            userService.create(username, email, password, Role.ROLE_ADMIN);
            log.info("Создан администратор '{}'", username);
        }
    }
}
