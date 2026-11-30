package com.eyatrooz.watch_store.common.email.EmailRecommendation.service;

import com.eyatrooz.watch_store.common.email.EmailService;
import com.eyatrooz.watch_store.common.email.EmailTemplates;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailRecommendationService {

    private static final String TITLE = "New recommendation";

    private final EmailService emailService;
    private final EmailTemplates emailTemplates;

    private final UserRepository userRepository;

    // Emails the visitor's recommendation to every owner
    public void send(String text){
        String html = emailTemplates.recommendation(TITLE, text.trim());

        for (String ownerEmail : userRepository.listOwnersEmails()) {
            emailService.sendEmail(ownerEmail, TITLE, html);
        }
    }
}
