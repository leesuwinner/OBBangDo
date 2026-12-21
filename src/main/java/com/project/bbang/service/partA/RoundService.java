package com.project.bbang.service.partA;

import com.project.bbang.entity.partA.SaleRound;
import com.project.bbang.repository.partA.SaleRoundRepository;
import com.project.bbang.service.partC.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

// 회차 마감 판정과 달성 수량 계산 (A파트)
// 달성 수량은 A의 round_stock이 아니라 C의 "결제 끝난 주문" 합계를 씁니다.
@Service
public class RoundService {

    private final SaleRoundRepository saleRoundRepository;
    private final OrderService orderService;

    public RoundService(SaleRoundRepository saleRoundRepository, OrderService orderService) {
        this.saleRoundRepository = saleRoundRepository;
        this.orderService = orderService;
    }

    // 이 회차에 결제된 빵 개수 합계 (C의 sumByRound 사용)
    public int countOrdered(Long roundId) {
        Long total = orderService.sumByRound(roundId).totalQuantity();
        return total == null ? 0 : total.intValue();
    }

    // 마감 시각이 지난 OPEN 회차를 모두 판정 (스케줄러가 주기적으로 부름). 처리한 회차 수를 돌려줘요.
    public int closeDueRounds() {
        List<SaleRound> rounds = saleRoundRepository.findByStatusAndDeadlineAtBefore("OPEN", LocalDateTime.now());
        for (SaleRound round : rounds) {
            judge(round);
        }
        return rounds.size();
    }

    // 관리자 "지금 마감": 마감 시각 전이라도 지금 판정해요
    public SaleRound closeNow(Long roundId) {
        SaleRound round = saleRoundRepository.findById(roundId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회차를 찾을 수 없어요"));
        if (!"OPEN".equals(round.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 마감된 회차예요");
        }
        judge(round);
        return round;
    }

    // 확정 / 불발 판정. 불발이면 C의 회차 환불을 이어서 실행해요.
    // @Transactional을 일부러 안 붙임: 환불은 토스 호출 단계마다 따로 커밋돼야 해서(C의 설계) 상태 저장을 먼저 끝내고 환불을 불러요.
    private void judge(SaleRound round) {
        int ordered = countOrdered(round.getId());
        if (ordered >= round.getMinQuantity()) {
            round.confirm();
            saleRoundRepository.save(round);
            System.out.println("회차 " + round.getId() + " 확정 (" + ordered + "/" + round.getMinQuantity() + ")");
            return;
        }
        round.fail();
        saleRoundRepository.save(round);
        System.out.println("회차 " + round.getId() + " 불발 (" + ordered + "/" + round.getMinQuantity() + ")");
        try {
            orderService.refundRound(round.getId());
        } catch (RuntimeException e) {
            // 환불이 일부 실패해도 회차 상태는 FAILED로 남아요. 관리자가 POST /api/admin/rounds/{id}/refunds로 다시 실행할 수 있어요.
            System.out.println("회차 " + round.getId() + " 환불 중 오류: " + e.getMessage());
        }
    }
}
