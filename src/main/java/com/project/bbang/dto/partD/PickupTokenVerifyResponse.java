package com.project.bbang.dto.partD;

import com.project.bbang.enums.OrderStatus;

import java.time.LocalDateTime;

public record PickupTokenVerifyResponse(
        String message,
        String orderNumber,
        String productName,
        int quantity,
        OrderStatus status,
        LocalDateTime pickedUpAt
) {
}