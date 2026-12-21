package com.project.bbang.dto.partC.order;

// 주문 상품 한 줄 (주문 당시 복사해 둔 이름·가격)
public record OrderItemResponse(
        Long productId,
        String productName,
        int productPrice,
        int quantity,
        int totalPrice      // productPrice × quantity
) {
}
