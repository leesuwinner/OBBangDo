package com.project.bbang.dto.partC.cart;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// POST /api/cart/items 요청 body
public record AddCartItemRequest(
        @NotNull(message = "상품을 선택해 주세요.")
        Long productId,

        @Min(value = 1, message = "수량은 1 이상이어야 합니다.")
        int quantity
) {
}
