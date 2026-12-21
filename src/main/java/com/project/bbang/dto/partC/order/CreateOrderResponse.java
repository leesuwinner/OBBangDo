package com.project.bbang.dto.partC.order;

// 주문 생성 응답. 프론트는 이 값으로 토스 결제창을 띄움
// orderNo → requestPayment의 orderId, orderName → orderName, payAmount → widgets.setAmount
public record CreateOrderResponse(
        String orderNo,
        String orderName,   // 예: "소금빵 외 1건"
        int totalAmount,    // 빵 값 + 수수료
        int usedPoint,
        int payAmount       // 실제로 결제할 금액 = totalAmount - usedPoint (0이면 토스 없이 포인트로만 결제)
) {
}
