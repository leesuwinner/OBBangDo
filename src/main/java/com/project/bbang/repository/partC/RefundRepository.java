package com.project.bbang.repository.partC;

import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

import com.project.bbang.enums.RefundStatus;

import com.project.bbang.entity.partC.Payment;
import com.project.bbang.entity.partC.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {
    // 결제의 환불 기록 (결제당 최대 1건)
    Optional<Refund> findByPayment(Payment payment);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Refund> findByPayment_Order_IdAndStatus(Long orderId, RefundStatus status);

    // 여러 결제의 환불 기록을 한 번에 (결제 내역 화면에서 N+1 방지)
    List<Refund> findByPaymentIn(Collection<Payment> payments);
}
