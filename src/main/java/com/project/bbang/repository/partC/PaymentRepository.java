package com.project.bbang.repository.partC;

import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

import com.project.bbang.entity.partC.Orders;
import com.project.bbang.entity.partC.Payment;
import com.project.bbang.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    // 토스 결제 키로 찾기 (같은 승인 요청이 두 번 들어왔는지 확인)
    Optional<Payment> findByPgPaymentKey(String pgPaymentKey);

    // 주문의 결제 시도 목록 (실패·재시도 포함, 시도한 순서대로)
    List<Payment> findByOrderOrderByIdAsc(Orders order);

    // 주문의 특정 상태 결제 하나 (환불할 PAID 결제 찾기)
    Optional<Payment> findFirstByOrderAndStatus(Orders order, PaymentStatus status);

    // 주문에 특정 상태 결제가 있는지 (결제 중(APPROVING)인 주문은 취소·만료하지 않으려고)
    boolean existsByOrderAndStatus(Orders order, PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Payment> findAllByOrderAndStatus(Orders order, PaymentStatus status);

    // 관리자 결제 내역. 주문번호도 보여줘야 해서 order를 같이 가져옴(N+1 방지)
    @EntityGraph(attributePaths = "order")
    Page<Payment> findAllBy(Pageable pageable);

    // 오래 남은 승인 중(APPROVING) 결제 찾기 (PaymentRecheckScheduler용)
    // 스케줄러는 요청 밖에서 돌아서 나중에 order를 꺼낼 수 없음 → order를 같이 가져옴
    @EntityGraph(attributePaths = "order")
    List<Payment> findByStatusAndCreatedAtBefore(PaymentStatus status, LocalDateTime time);
}
