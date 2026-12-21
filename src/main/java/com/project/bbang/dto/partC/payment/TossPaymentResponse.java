package com.project.bbang.dto.partC.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// 토스 승인 API 응답에서 우리가 쓰는 값만 받는 용도 (프론트로 나가지 않음)
// 토스 응답에는 필드가 아주 많아서, 모르는 필드는 무시하라고 표시
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentResponse(
        String paymentKey,
        String orderId,     // = 우리 orderNo
        String status,      // DONE이면 승인 완료
        String method,      // 카드, 간편결제, 계좌이체 등 (토스가 보낸 그대로 저장)
        int totalAmount,
        String approvedAt   // 예: 2026-12-09T13:10:00+09:00 (OffsetDateTime 형식 문자열)
) {
}
