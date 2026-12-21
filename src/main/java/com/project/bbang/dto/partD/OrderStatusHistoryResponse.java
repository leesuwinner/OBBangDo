package com.project.bbang.dto.partD;

import com.project.bbang.enums.OrderStatus;
import com.project.bbang.entity.partD.OrderStatusHistory;

import java.time.LocalDateTime;

public record OrderStatusHistoryResponse(
        OrderStatus previousStatus,
        OrderStatus nextStatus,
        LocalDateTime changedAt
) {
    public static OrderStatusHistoryResponse from(OrderStatusHistory history){
        return new OrderStatusHistoryResponse(
                history.getPreviousStatus(),
                history.getNextStatus(),
                history.getChangedAt()
        );
    }
}
