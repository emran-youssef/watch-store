package com.eyatrooz.watch_store.common.email.EmailRecommendation.controller;

import com.eyatrooz.watch_store.common.email.EmailRecommendation.dto.EmailRecommendationRequest;
import com.eyatrooz.watch_store.common.email.EmailRecommendation.service.EmailRecommendationService;
import com.eyatrooz.watch_store.security.ratelimit.ClientIp;
import com.eyatrooz.watch_store.security.ratelimit.RateLimitProperties;
import com.eyatrooz.watch_store.security.ratelimit.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// The footer recommendation box: anyone can send one, no login needed
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/recommendations")
public class EmailRecommendationController {

    private final RateLimiter rateLimiter;
    private final RateLimitProperties limits;
    private final EmailRecommendationService recommendationService;

    @PostMapping
    public ResponseEntity<Void> send(@Valid @RequestBody EmailRecommendationRequest request, HttpServletRequest http){
        rateLimiter.check("recommendation:" + ClientIp.from(http), limits.recommendation());
        recommendationService.send(request.text());
        return ResponseEntity.noContent().build();
    }
}
