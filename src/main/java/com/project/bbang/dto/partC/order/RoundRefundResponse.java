package com.project.bbang.dto.partC.order;

import java.util.List;

// 미달 회차 일괄 환불 결과
public record RoundRefundResponse(
        Long deliveryRoundId,
        int targetCount,            // 대상 주문 수
        int successCount,           // 환불(또는 결제 전 취소) 성공
        List<String> failedOrderNos // 실패한 주문번호 (관리자가 따로 처리)
) {
}
