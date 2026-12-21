package com.Portfolio.OBBangDo.controller;

import com.Portfolio.OBBangDo.dto.PointHistoryResponse;
import com.Portfolio.OBBangDo.service.PointService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// 테스트용. C·D가 실제로 호출하게 되면 이 파일은 지우기
@RestController
@RequestMapping("/api/admin/test/points")
public class PointTestController {
    private final PointService pointService;

    public PointTestController(PointService pointService) {
        this.pointService = pointService;
    }

    @PostMapping("/pay")        // 결제: 사용 + 적립 예정
    public List<PointHistoryResponse> pay(@RequestParam Long userId, @RequestParam Long orderId,
                                          @RequestParam int use, @RequestParam int earn) {
        if (use > 0) pointService.use(userId, orderId, use);
        pointService.earnPending(userId, orderId, earn);
        return pointService.findHistory(userId);
    }

    @PostMapping("/pickup")     // 픽업 완료: 확정
    public void pickup(@RequestParam Long orderId) {
        pointService.confirmEarn(orderId);
    }

    @PostMapping("/cancel")     // 취소: 적립 예정 취소 + 사용 복원
    public void cancel(@RequestParam Long orderId) {
        pointService.cancelOrder(orderId);
    }
}

/*
*
* // [C] 결제 완료 처리 안 (주문 저장해서 orderId 생긴 뒤에)
if (usedPoint > 0) {
    pointService.use(userId, order.getId(), usedPoint);     // 잔액 부족이면 400 POINT_NOT_ENOUGH
}
pointService.earnPending(userId, order.getId(), earnPoint);

// [D] 픽업 완료로 상태 바꿀 때
pointService.confirmEarn(order.getId());

// [C·D] 주문 취소할 때 (포인트 안 쓴 주문이어도 그냥 불러도 됨)
pointService.cancelOrder(order.getId());
*
*
*
*
*
*
* */