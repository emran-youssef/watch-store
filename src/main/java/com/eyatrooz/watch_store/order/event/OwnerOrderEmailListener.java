package com.eyatrooz.watch_store.order.event;

import com.eyatrooz.watch_store.common.email.EmailService;
import com.eyatrooz.watch_store.common.email.EmailTemplates;
import com.eyatrooz.watch_store.order.entity.OrderItem;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
public class OwnerOrderEmailListener {

    private final EmailService emailService;
    private final EmailTemplates emailTemplates;

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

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

        String number = emailTemplates.orderNumber(event.orderId());
        String title = "New order #" + number;

        String html = emailTemplates.ownerOrder(title, number, items, orderLink(event));

        for (String ownerEmail : ownerEmails) {
            // send the email to the owner
            emailService.sendEmail(ownerEmail, title, html);
        }
    }

    // Brand and name, plus the quantity when it is more than 1
    private String itemLine(OrderItem item){
        String line = item.getProduct().getBrand() + " " + item.getProductNameSnapshot();
        return item.getQuantity() > 1 ? line + " × " + item.getQuantity() : line;
    }

    // The owner's order page: {site}/admin/orders/{id}
    private String orderLink(OrderEmailEvent event){
        return emailTemplates.link("/admin/orders/" + event.orderId());
    }
}
