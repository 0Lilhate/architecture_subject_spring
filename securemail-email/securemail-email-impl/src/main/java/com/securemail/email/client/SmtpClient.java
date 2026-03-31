package com.securemail.email.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SmtpClient {

    private final JavaMailSender mailSender;

    public void send(String to, String subject, String from) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setFrom(from);
        message.setText("Encrypted document attached.");
        mailSender.send(message);
        log.info("SMTP message sent to={}, subject={}", to, subject);
    }
}
