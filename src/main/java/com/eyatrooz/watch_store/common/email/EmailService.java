package com.eyatrooz.watch_store.common.email;

public interface EmailService {
    void sendEmail(String to, String subject, String html);
}
