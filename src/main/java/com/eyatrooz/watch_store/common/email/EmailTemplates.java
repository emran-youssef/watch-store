package com.eyatrooz.watch_store.common.email;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class EmailTemplates {

    private final ITemplateEngine templateEngine;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // Short order number for customers, like 3F2A9C1E
    public String orderNumber(UUID id){
        return id.toString().substring(0, 8).toUpperCase();
    }

    // The site address plus the path, like {site}/orders/{id}
    public String link(String path){
        // Removes an ending slash, so the link never has "//"
        String site = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        return site + path;
    }

    // Fills templates/email/code.html with the register code
    public String code(String code){
        var context = new Context();
        context.setVariable("code", code);
        return templateEngine.process("email/code", context);
    }

    // Fills templates/email/order.html for the customer
    public String order(String title, List<String> lines, String number, String link, boolean guest){
        var context = new Context();
        context.setVariable("title", title);
        context.setVariable("lines", lines);
        context.setVariable("number", number);
        context.setVariable("link", link);
        context.setVariable("guest", guest);
        return templateEngine.process("email/order", context);
    }

    // Fills templates/email/owner-order.html for the owners
    public String ownerOrder(String title, String number, List<String> items, String link){
        var context = new Context();
        context.setVariable("title", title);
        context.setVariable("number", number);
        context.setVariable("items", items);
        context.setVariable("link", link);
        return templateEngine.process("email/owner-order", context);
    }

    // Fills templates/email/recommendation.html for the owners
    public String recommendation(String title, String text){
        var context = new Context();
        context.setVariable("title", title);
        context.setVariable("text", text);
        return templateEngine.process("email/recommendation", context);
    }
}
