package com.eyatrooz.watch_store.order.dto.request;

import com.eyatrooz.watch_store.order.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;

// Used as the request body when the owner moves an order forward
public record ChangeOrderStatusRequest(
        @NotNull(message = "Please choose the new status") OrderStatus status)
{ }
