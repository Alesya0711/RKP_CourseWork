
package com.example.memorizer.controller;

import com.example.memorizer.service.MailGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mail")
public class MailTestController {

    private final MailGateway mailGateway;

    public MailTestController(MailGateway mailGateway) {
        this.mailGateway = mailGateway;
    }

    @PostMapping("/test")
    public ResponseEntity<String> sendTestEmail(
            @RequestParam String email
    ) {
        mailGateway.send(
                email,
                "Тестовое письмо MEMORIZER",
                """
                Здравствуйте!

                Это тестовое письмо от платформы MEMORIZER.

                Подключение электронной почты успешно настроено.

                Теперь вы сможете получать напоминания о повторении карточек.
                """
        );

        return ResponseEntity.ok("Тестовое письмо отправлено");
    }
}
