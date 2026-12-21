package com.project.bbang.dto.partC.order;

import java.time.LocalDateTime;
import java.util.List;

// 주문 상세 (주문 + 주문상품 목록)
public record OrderDetailResponse(
        String orderNo,
        String status,              // OrderStatus 이름 (예: RECEIVED)
        String statusDescription,   // 화면 표시용 (예: 주문접수)
        Long deliveryRoundId,
        List<OrderItemResponse> items,
        int itemsAmount,            // 빵 값 합계
        int feeRate,                // 수수료율(%)
        int feeAmount,              // 수수료 = totalAmount - itemsAmount (저장하지 않고 계산)
        int totalAmount,            // 빵 값 + 수수료
        int usedPoint,
        int payAmount,              // totalAmount - usedPoint
        int earnPoint,
        String cancelReason,        // 취소된 주문만 값이 있음
        LocalDateTime canceledAt,
        LocalDateTime createdAt
) {
}
