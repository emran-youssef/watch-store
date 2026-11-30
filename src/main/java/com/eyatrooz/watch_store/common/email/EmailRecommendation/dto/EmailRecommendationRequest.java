package com.eyatrooz.watch_store.common.email.EmailRecommendation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Used as the request body when a visitor sends a recommendation from the footer
public record EmailRecommendationRequest(

        @NotBlank(message = "Please write your recommendation")
        @Size(max = 1000, message = "Your recommendation must be at most 1000 characters")
        String text
) {
}
