package com.project.bbang.scheduler;

import com.project.bbang.service.partC.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

// 오래 남은 승인 중(APPROVING) 결제를 1분마다 확인해서 정리
// 승인 API 응답을 못 받았거나 승인 직후 서버가 죽으면 결제가 APPROVING으로 남음
// → 토스 조회 API로 실제 상태를 보고 PAID(완료) 또는 FAILED(실패)로 바꿈
@Component
public class PaymentRecheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(PaymentRecheckScheduler.class);

    // 승인 요청 중인 결제를 건드리지 않으려고, 만든 지 3분이 지난 것만 봄
    private static final int WAIT_MINUTES = 3;

    private final PaymentService paymentService;

    public PaymentRecheckScheduler(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // fixedDelay: 이전 실행이 끝나고 60초 뒤에 다시 실행 (겹쳐서 돌지 않음)
    // initialDelay: 앱이 켜지고 60초 뒤부터 시작
    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void recheck() {
        int resolved = paymentService.recheckApprovingPayments(LocalDateTime.now().minusMinutes(WAIT_MINUTES));
        if (resolved > 0) {
            log.info("승인 중이던 결제 {}건을 정리했습니다.", resolved);
        }
    }
}
