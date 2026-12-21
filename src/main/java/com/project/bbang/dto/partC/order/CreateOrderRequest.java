package com.project.bbang.dto.partC.order;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// POST /api/orders 요청 body. 상품 목록은 서버가 장바구니에서 꺼내서 받지 않음
public record CreateOrderRequest(
        @NotNull(message = "회차를 선택해 주세요.")
        Long deliveryRoundId,

        @Min(value = 0, message = "사용 포인트는 0 이상이어야 합니다.")
        int usedPoint
) {
}
