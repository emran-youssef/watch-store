package com.eyatrooz.watch_store.order.event;

import com.eyatrooz.watch_store.common.email.EmailService;
import com.eyatrooz.watch_store.common.email.EmailTemplates;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

@Component
@RequiredArgsConstructor
public class OrderEmailListener {

    private final EmailService emailService;
    private final EmailTemplates emailTemplates;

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

            default -> {
                return;
            }
        }

        String number = emailTemplates.orderNumber(event.orderId());

        String html = emailTemplates.order(
                title, lines, number, orderLink(event), event.guest());

            emailService.sendEmail(event.email(), title, html);
    }



    // Guest: {site}/order/{id}, customer: {site}/orders/{id}
    private String orderLink(OrderEmailEvent event){
        String path = event.guest() ? "/order/" : "/orders/";
        return emailTemplates.link(path + event.orderId());
    }
}
