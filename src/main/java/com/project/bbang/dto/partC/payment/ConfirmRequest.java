package com.project.bbang.dto.partC.payment;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

// POST /api/payments/confirm 요청 body
// 토스 결제창이 successUrl로 돌려준 값 3개를 프론트가 그대로 보내줌
// 전액 포인트 결제(결제할 금액 0원)면 토스를 안 거치니 paymentKey 없이 amount 0으로 보냄
public record ConfirmRequest(
        String paymentKey,

        @NotBlank(message = "주문번호가 없습니다.")
        String orderId,     // 토스 이름은 orderId지만 값은 우리 orderNo

        @Min(value = 0, message = "금액이 올바르지 않습니다.")
        int amount
) {
}
