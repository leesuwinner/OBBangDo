package com.project.bbang.dto.partC.payment;

import java.time.LocalDateTime;

// 결제 내역 한 줄 (결제 시도 한 번 = 한 줄, 환불이 있으면 같이 보여줌)
public record PaymentResponse(
        Long paymentId,
        String orderNo,
        String method,
        int amount,
        String status,              // PaymentStatus 이름
        String statusDescription,
        LocalDateTime approvedAt,
        LocalDateTime createdAt,
        Integer refundAmount,       // 환불이 없으면 null
        String refundStatus,        // RefundStatus 이름, 없으면 null
        LocalDateTime refundedAt    // 환불 기록의 마지막 수정 시각, 없으면 null
) {
}
