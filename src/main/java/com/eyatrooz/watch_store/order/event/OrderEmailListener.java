package com.eyatrooz.watch_store.order.event;

import com.eyatrooz.watch_store.common.email.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderEmailListener {

    private final EmailService emailService;
    private final ITemplateEngine templateEngine;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    // Runs only after the order change is saved; a rolled-back change sends nothing
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderChanged(OrderEmailEvent event){
        String title;
        List<String> lines;

        switch (event.status()){
            case CONFIRMED ->
            {
                title = "Your order has been placed";
                lines = List.of("Thank you for your order.",
                        "We'll let you know when it's on the way.");
            }
            case OUT_FOR_DELIVERY ->
            {
                title = "Your order is on the way";
                lines = List.of("Your order is out for delivery.",
                        "Please keep your phone close, the driver may call you.",
                        "Payment is cash on delivery.");
            }
            case DELIVERED ->
            {
                title = "Your order was delivered";
                lines = List.of("Your order was delivered.",
                        "Thank you for shopping with us.");
            }
            case CANCELLED ->
            {
                title = "Your order was cancelled";
                lines = List.of("Sorry, your order was cancelled by the store.",
                        "If you have questions, please contact us.");
            }
            // PENDING never sends an email
            default -> {
                return;
            }
        }

        var context = new Context();
        context.setVariable("title", title);
        context.setVariable("lines", lines);
        // Short order number for customers, like 3F2A9C1E
        context.setVariable("number", event.orderId().toString().substring(0, 8).toUpperCase());
        context.setVariable("link", orderLink(event));
        context.setVariable("guest", event.guest());

        // Fills templates/email/order.html
        String html = templateEngine.process("email/order", context);

        emailService.send(event.email(), title, html);
    }



    // Guest: {site}/order/{id}, customer: {site}/orders/{id}
    private String orderLink(OrderEmailEvent event){
        // Removes an ending slash, so the link never has "//"
        String site = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        String path = event.guest() ? "/order/" : "/orders/";
        return site + path + event.orderId();
    }
}
