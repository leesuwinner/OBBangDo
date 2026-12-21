package com.project.bbang.dto.partC.cart;

public record CartItemResponse(
        Long cartItemId,    // 수량 변경·빼기 때 경로에 쓰는 번호
        Long productId,
        String productName,
        int productPrice,
        int quantity,
        int totalPrice      // productPrice × quantity
) {
}
