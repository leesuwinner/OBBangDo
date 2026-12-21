package com.project.bbang.dto.partC.cart;

import java.util.List;

public record CartResponse(
        List<CartItemResponse> items,
        int itemsAmount,    // 빵값 합계
        int feeRate,        // 수수료율
        int totalAmount     // 최종 가격
) {
}
