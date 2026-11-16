package com.eyatrooz.watch_store.order.event;

import com.eyatrooz.watch_store.common.email.EmailService;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OwnerOrderEmailListener {

    private final EmailService emailService;
    private final ITemplateEngine templateEngine;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    // Tells every owner about a confirmed order, after the order is saved
    public void onOrderChanged(OrderEmailEvent event){
        if (event.status() != OrderStatus.CONFIRMED)
            return;

        var ownerEmails = userRepository.listOwnersEmails();
        if (ownerEmails.isEmpty())
            return;

        var order = orderRepository.findWithItemsById(event.orderId()).orElse(null);
        if (order == null)
            return;

        // One line per watch, like "Rolex Datejust × 2", in the order they were added
        List<String> items = order.getItems().stream()
                .sorted(Comparator.comparing(OrderItem::getId))
                .map(this::itemLine)
                .toList();

        String number = event.orderId().toString().substring(0, 8).toUpperCase();
        String title = "New order #" + number;

        var context = new Context();
        context.setVariable("title", title);
        context.setVariable("number", number);
        context.setVariable("items", items);
        context.setVariable("link", orderLink(event));

        // Fills templates/email/owner-order.html
        String html = templateEngine.process("email/owner-order", context);

        for (String ownerEmail : ownerEmails) {
            emailService.send(ownerEmail, title, html);
        }
    }

    // Brand and name, plus the quantity when it is more than 1
    private String itemLine(OrderItem item){
        String line = item.getProduct().getBrand() + " " + item.getProductNameSnapshot();
        return item.getQuantity() > 1 ? line + " × " + item.getQuantity() : line;
    }

    // The owner's order page: {site}/admin/orders/{id}
    private String orderLink(OrderEmailEvent event){
        // Removes an ending slash, so the link never has "//"
        String site = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        return site + "/admin/orders/" + event.orderId();
    }
}
