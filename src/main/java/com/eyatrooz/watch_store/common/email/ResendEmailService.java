package com.eyatrooz.watch_store.common.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class ResendEmailService implements EmailService {

    private final RestClient client;
    private final boolean enabled;
    private final String from;

    // 3 tries in total: waits 5 seconds, then 10 seconds; only network problems, 429 and 5xx are retried
    private final RetryTemplate retryTemplate = new RetryTemplate(RetryPolicy.builder()
            .maxRetries(2)
            .delay(Duration.ofSeconds(5))
            .multiplier(2)
            .includes(ResourceAccessException.class,
                    HttpServerErrorException.class,
                    HttpClientErrorException.TooManyRequests.class)
            .build());

    public ResendEmailService(@Value("${app.email.enabled}") boolean enabled,
                              @Value("${app.email.from}") String from,
                              @Value("${app.email.api-key}") String apiKey) {
        this.enabled = enabled;
        this.from = from;

        var factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));

        // RESEND API CALL
        this.client = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("User-Agent", "watch-store")
                .build();
    }

    @Async
    @Override
    // Sends an HTML email in the background; retries if Resend can't be reached, logs if it still fails
    public void sendEmail(String to, String subject, String html) {
        if (!enabled) {
            log.info("------ Email skipped (emails are off): to={}, subject={} ------", to, subject);
            return;
        }

        try {
            // API CALL
            retryTemplate.invoke(() -> client.post()
                    .uri("/emails")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "from", from,
                            "to", List.of(to),
                            "subject", subject,
                            "html", html))
                    .retrieve()
                    .toBodilessEntity());
            log.info("------ Email sent: to={}, subject={} ------", to, subject);
        } catch (RestClientException e) {
            log.warn("------ Email failed: to={}, subject={}, reason={} ------", to, subject, e.getMessage());
        }
    }
}