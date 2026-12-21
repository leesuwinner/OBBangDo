package com.project.bbang.dto.partC.payment;

import jakarta.validation.constraints.NotBlank;

// POST /api/payments/fail 요청 body
// 토스 결제창이 failUrl로 돌려준 값을 프론트가 그대로 보내줌
public record FailRequest(
        @NotBlank(message = "주문번호가 없습니다.")
        String orderId,     // 우리 orderNo
        String code,        // 토스 에러 코드 (예: PAY_PROCESS_CANCELED = 사용자가 결제창을 닫음)
        String message      // 토스 에러 메시지
) {
}
