package com.eyatrooz.watch_store.common.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.email.enabled}")
    private boolean enabled;

    @Value("${app.email.from}")
    private String from;

    @Async
    //Sends a plain text email in the background on another thread.
   public void send(String to, String subject, String text){

        if(!enabled) {
            log.info("------ Email skipped (emails are off): to={}, subject={} ------", to, subject);
            return;
        }

        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);

        try {
            mailSender.send(message);
            log.info("------ Email sent: to={}, subject={} ------", to, subject);
        } catch (MailException e){
            log.warn("------ Email failed: to={}, subject={}, reason={} ------", to, subject, e.getMessage());
        }

    }
}
