package com.example.memorizer.service;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SmtpMailGatewayTest {

    @Test
    void buildsMessageWithRecipientSenderSubjectAndRussianBody() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        SmtpMailGateway gateway = new SmtpMailGateway(sender, "noreply@memorizer.local");

        gateway.send("anna@x.ru", "Пора повторить карточки: 3", "У вас 3 карточки к повторению.");

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(captor.capture());
        MimeMessage sent = captor.getValue();
        assertThat(sent.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo("anna@x.ru");
        assertThat(sent.getFrom()[0].toString()).isEqualTo("noreply@memorizer.local");
        assertThat(sent.getSubject()).isEqualTo("Пора повторить карточки: 3");
        assertThat(sent.getContent().toString()).contains("3 карточки");
    }
}
