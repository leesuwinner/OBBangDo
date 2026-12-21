package com.project.bbang.dto.partD;

import com.project.bbang.enums.OrderStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AdminShippingRoundResponse(
        Long id,
        LocalDate departureDate,
        LocalTime departureTime,
        LocalDateTime pickupDeadline,
        int orderCount,
        OrderStatus commonStatus,
        OrderStatus nextStatus
) {
}
