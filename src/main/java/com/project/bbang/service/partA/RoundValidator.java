package com.project.bbang.service.partA;

import com.project.bbang.entity.partA.SaleRound;
import com.project.bbang.repository.partA.SaleRoundRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

// C의 OrderService.createOrder가 부르는 회차 검증 (C의 "TODO(병합): A의 회차 검증 연결" 자리)
// RoundService와 일부러 나눴어요: RoundService는 C의 OrderService를 쓰기 때문에,
// OrderService가 RoundService를 다시 부르면 서로를 물고 서버가 안 켜져요(순환 의존).
@Service
public class RoundValidator {

    private final SaleRoundRepository saleRoundRepository;

    public RoundValidator(SaleRoundRepository saleRoundRepository) {
        this.saleRoundRepository = saleRoundRepository;
    }

    // 있는 회차이고, 모집 중(OPEN)이고, 마감 전인지 확인해요. 아니면 IllegalStateException (C 예외 처리에서 409)
    public void requireOpenRound(Long roundId) {
        SaleRound round = saleRoundRepository.findById(roundId)
                .orElseThrow(() -> new IllegalStateException("존재하지 않는 회차입니다."));
        if (!"OPEN".equals(round.getStatus()) || !LocalDateTime.now().isBefore(round.getDeadlineAt())) {
            throw new IllegalStateException("주문이 마감된 회차입니다.");
        }
    }
}
