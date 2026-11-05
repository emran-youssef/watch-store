package com.eyatrooz.watch_store.common.email;

import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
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
    //Sends an HTML email in the background on another thread.
   public void send(String to, String subject, String html){

        if(!enabled) {
            log.info("------ Email skipped (emails are off): to={}, subject={} ------", to, subject);
            return;
        }

        try {
            var message = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            // true = the body is HTML, not plain text
            helper.setText(html, true);

            mailSender.send(message);
            log.info("------ Email sent: to={}, subject={} ------", to, subject);
        } catch (MailException | MessagingException e){
            log.warn("------ Email failed: to={}, subject={}, reason={} ------", to, subject, e.getMessage());
        }


    }
}
