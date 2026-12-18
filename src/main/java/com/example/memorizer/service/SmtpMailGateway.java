package com.example.memorizer.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Реализация интерфейса {@link MailGateway} для отправки электронных писем
 * через SMTP-сервер с использованием Spring Mail.
 * Параметры подключения к почтовому серверу задаются в application.properties.
 */
@Component
public class SmtpMailGateway implements MailGateway {

    /** Компонент Spring Mail для создания и отправки электронных писем. */
    private final JavaMailSender mailSender;

    /** Адрес электронной почты, используемый в качестве отправителя. */
    private final String from;

    /**
     * Создаёт шлюз отправки писем и задаёт адрес отправителя.
     *
     * @param mailSender компонент для работы с почтовым сервером
     * @param from адрес отправителя, задаваемый свойством app.mail.from;
     *             если свойство не указано, используется значение по умолчанию
     */
    public SmtpMailGateway(JavaMailSender mailSender,
                           @Value("${app.mail.from:noreply@memorizer.local}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    /**
     * Создаёт и отправляет текстовое электронное письмо указанному получателю.
     * Для формирования сообщения используется кодировка UTF-8.
     * В случае ошибки подготовки сообщения выбрасывается исключение
     * {@link MailPreparationException}.
     *
     * @param to адрес электронной почты получателя
     * @param subject тема письма
     * @param body текст сообщения
     */
    @Override
    public void send(String to, String subject, String body) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, false);
        } catch (MessagingException e) {
            throw new MailPreparationException(e);
        }
        mailSender.send(message);
    }
}