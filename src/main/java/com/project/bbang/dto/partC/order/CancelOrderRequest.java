package com.project.bbang.dto.partC.order;

import jakarta.validation.constraints.Size;

// 주문 취소 요청 body. 고객은 사유를 안 적어도 되고, 관리자는 꼭 적어야 함(서비스에서 확인)
public record CancelOrderRequest(
        @Size(max = 200, message = "취소 사유는 200자까지 쓸 수 있습니다.")
        String reason
) {
}
