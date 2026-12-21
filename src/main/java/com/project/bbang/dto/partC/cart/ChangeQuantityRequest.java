package com.project.bbang.dto.partC.cart;

import jakarta.validation.constraints.Min;

// PATCH /api/cart/items/{itemId} 요청 body
// 0을 보내면 그 상품을 장바구니에서 뺌
public record ChangeQuantityRequest(
        @Min(value = 0, message = "수량은 0 이상이어야 합니다.")
        int quantity
) {
}
