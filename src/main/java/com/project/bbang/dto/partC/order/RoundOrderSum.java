package com.project.bbang.dto.partC.order;

// 회차별 주문 합계 (A의 달성률 계산용, API로 나가지 않고 서비스끼리 주고받음)
// JPQL의 count, sum 결과가 Long으로 나와서 Long으로 받음
public record RoundOrderSum(
        Long orderCount,    // 주문 수
        Long totalQuantity, // 빵 개수 합계
        Long itemsAmount    // 빵 값 합계
) {
}
