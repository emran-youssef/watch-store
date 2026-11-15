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
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final ITemplateEngine templateEngine;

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
    //Sends an HTML email in the background on another thread.
   public void send(String to, String subject, String html){
        deliver(to, subject, html);
    }

    @Async
    // Fills templates/email/code.html with the register code, then sends it in the background
    public void sendCode(String to, String code){
        var context = new Context();
        context.setVariable("code", code);
        String html = templateEngine.process("email/code", context);

        // Not send(): a call inside this class skips @Async, this method is already in the background
        deliver(to, "Your verification code", html);
    }

    // Sends the email; tries again if Gmail can't be reached, logs if it still fails
    private void deliver(String to, String subject, String html){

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
