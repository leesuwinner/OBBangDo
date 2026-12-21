package com.project.bbang.scheduler.partD;

import com.project.bbang.service.partD.ShippingOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component // Spring Bean 등록
@RequiredArgsConstructor // final 필드의 생성자 자동 생성
@Slf4j // 로그 출력 기능 제공
public class OrderScheduler {
    private final ShippingOrderService orderService;

    @Scheduled(fixedDelay = 60000)// 60초 간격으로 메서드 자동 실행
    public void processUnpickedOrders() {

        // 미수령 주문 처리 Service 호출
        int count = orderService.notPickedUpOrders();

        // 처리 건수가 0보다 큰 경우 로그 출력
        if (count > 0) {
            log.info("미수령 주문 처리 완료: {}건", count);
        }
    }
}
