package com.project.bbang.dto.partC.order;

import java.time.LocalDateTime;

// 관리자 주문 목록의 한 줄
public record OrderSummaryResponse(
        String orderNo,
        Long userId,
        Long deliveryRoundId,
        String status,
        String statusDescription,
        int totalAmount,
        int usedPoint,
        int payAmount,
        LocalDateTime createdAt
) {
}
