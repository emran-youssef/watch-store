package com.eyatrooz.watch_store.order.service;

import com.eyatrooz.watch_store.common.dto.PageResponse;
import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.order.dto.response.AdminOrderSummary;
import com.eyatrooz.watch_store.order.enums.OrderStatus;
import com.eyatrooz.watch_store.order.repository.OrderRepository;
import com.eyatrooz.watch_store.product.helpers.PageRequests;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    private final OrderRepository orderRepository;


    @Transactional(readOnly = true)
    // The owner's orders with the given status (customer and guest), newest first, one page at a time
    public PageResponse<AdminOrderSummary> listOrders(int page, int size, OrderStatus status){
        // The owner never sees an order that is still PENDING
        if (status == OrderStatus.PENDING) {
            throw new ApiException(ErrorType.VALIDATION_FAILED,
                    "Pending orders can't be listed. An order shows here once it is confirmed.");
        }

        var orders = orderRepository.listOrdersByStatus(PageRequests.of(page, size, Sort.unsorted()), status);

        log.info("------ Owner orders listed: status={}, page={}, size={}, count={} ------",
                status, page, size, orders.getNumberOfElements());

        return PageResponse.from(orders.map(AdminOrderSummary::from));
    }
}
