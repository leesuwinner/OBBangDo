package com.project.bbang.scheduler;

import com.project.bbang.service.partC.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

// 오래된 결제대기 주문을 5분마다 "결제 시간 초과"로 취소
// 결제창을 열었다가 그냥 떠나면 주문이 결제대기로 남아서, 관리자 목록에 계속 쌓이는 걸 막음
// TODO(병합): A의 회차가 들어오면 "회차 출발 30분 전 자동 만료"로 기준 바꾸기
@Component
public class PendingOrderExpireScheduler {

    private static final Logger log = LoggerFactory.getLogger(PendingOrderExpireScheduler.class);

    // 주문을 만든 지 30분이 지나면 만료 (토스 결제 인증은 10분이면 만료돼서 30분이면 넉넉함)
    private static final int EXPIRE_MINUTES = 30;

    private final OrderService orderService;

    public PendingOrderExpireScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    // fixedDelay: 이전 실행이 끝나고 5분 뒤에 다시 실행, initialDelay: 앱이 켜지고 1분 뒤부터
    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void expire() {
        int expired = orderService.expirePendingOrders(LocalDateTime.now().minusMinutes(EXPIRE_MINUTES));
        if (expired > 0) {
            log.info("오래된 결제대기 주문 {}건을 만료했습니다.", expired);
        }
    }
}
