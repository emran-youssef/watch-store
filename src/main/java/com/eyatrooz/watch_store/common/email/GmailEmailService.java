package com.eyatrooz.watch_store.common.email;

import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class GmailEmailService implements EmailService {

    private final JavaMailSender mailSender;

    // 3 tries in total: waits 5 seconds, then 10 seconds; only Gmail or network problems are retried
    private final RetryTemplate retryTemplate = new RetryTemplate(RetryPolicy.builder()
            .maxRetries(2)
            .delay(Duration.ofSeconds(5))
            .multiplier(2)
            .includes(MailSendException.class)
            .build());

    @Value("${app.email.enabled}")
    private boolean enabled;

    @Value("${app.email.from}")
    private String from;

    @Async
    @Override
    // Sends an HTML email in the background; retries if Gmail can't be reached, logs if it still fails
    public void sendEmail(String to, String subject, String html) {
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

            // Tries again if Gmail can't be reached
            retryTemplate.invoke(() -> mailSender.send(message));
            log.info("------ Email sent: to={}, subject={} ------", to, subject);
        } catch (MailException | MessagingException e){
            log.warn("------ Email failed: to={}, subject={}, reason={} ------", to, subject, e.getMessage());
        }


    }
}
