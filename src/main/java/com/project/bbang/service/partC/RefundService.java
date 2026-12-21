package com.project.bbang.service.partC;

import jakarta.persistence.PersistenceContext;

import jakarta.persistence.EntityManager;

import com.project.bbang.enums.OrderStatus;

import com.project.bbang.enums.OrderStatusActorType;

import com.project.bbang.service.partD.OrderStatusHistoryService;

import com.project.bbang.client.TossPaymentClient;
import com.project.bbang.client.TossPaymentException;
import com.project.bbang.entity.partC.Orders;
import com.project.bbang.entity.partC.Payment;
import com.project.bbang.entity.partC.Refund;
import com.project.bbang.enums.PaymentStatus;
import com.project.bbang.enums.RefundReason;
import com.project.bbang.enums.RefundStatus;
import com.project.bbang.repository.partC.OrderRepository;
import com.project.bbang.repository.partC.PaymentRepository;
import com.project.bbang.repository.partC.RefundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

// 전액 환불. 고객 취소·관리자 취소·회차 미달이 모두 여기로 들어옴
//
// 왜 @Transactional을 안 쓰나?
// 토스 취소 API는 DB 트랜잭션으로 되돌릴 수 없는 "바깥 일"이라서, 한 트랜잭션으로 묶으면
// 토스에서는 환불됐는데 DB는 롤백되는 일이 생길 수 있음
// 그래서 단계마다 따로 커밋해서, 중간에 멈춰도 어디까지 했는지 기록이 남게 함
//   1. REQUESTED 저장(커밋) → 2. 토스 취소 → 3. PG_CANCELED + 결제·주문 취소(커밋) → 4. 포인트 → COMPLETED(커밋)
@Service
public class RefundService {
    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final TossPaymentClient tossPaymentClient;
    private final TransactionTemplate transactionTemplate;
    private final OrderStatusHistoryService orderStatusHistoryService;
    @PersistenceContext
    private EntityManager entityManager;

    public RefundService(RefundRepository refundRepository, PaymentRepository paymentRepository, OrderRepository orderRepository,
                         TossPaymentClient tossPaymentClient, PlatformTransactionManager transactionManager,
                         OrderStatusHistoryService orderStatusHistoryService) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.tossPaymentClient = tossPaymentClient;
        // TransactionTemplate: "이 블록만 한 트랜잭션으로" 묶을 때 씀 (@Transactional의 코드 버전)
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.orderStatusHistoryService = orderStatusHistoryService;
    }

    // 결제 완료된 주문을 전액 환불하고 주문을 취소 상태로 만듦
    // 상태 확인(취소 가능한 상태인지)은 부르는 쪽(OrderService)에서 함
    public void refundOrder(Orders order, RefundReason reason, String cancelReason) {
        refundOrder(order, reason, cancelReason, null);
    }

    public void refundOrder(Orders order, RefundReason reason, String cancelReason, Long adminUserId) {
        if (reason == RefundReason.ADMIN_CANCEL && adminUserId == null) {
            throw new IllegalArgumentException("관리자 취소에는 관리자 ID가 필요합니다.");
        }
        // Phase 1: reserve under the same lock used by D. No external call inside the transaction.
        RefundWork work = transactionTemplate.execute(tx -> {
            Orders locked = orderStatusHistoryService.lockOrder(order.getId());
            validateRefundStatus(locked, reason);
            Payment payment = paymentRepository.findFirstByOrderAndStatus(locked, PaymentStatus.PAID)
                    .orElseThrow(() -> new IllegalStateException("환불할 결제가 없습니다. orderNo=" + locked.getOrderNo()));
            if (payment.getAmount() > 0 && !tossPaymentClient.isConfigured()) {
                throw new IllegalStateException("토스 시크릿 키가 설정되지 않아 환불할 수 없습니다.");
            }
            Optional<Refund> existing = refundRepository.findByPayment(payment);
            Refund refund;
            if (existing.isPresent()) {
                refund = existing.get();
                entityManager.refresh(refund);
                if (refund.getStatus() != RefundStatus.REQUESTED || refund.getReason() != reason) {
                    throw new IllegalStateException("이미 환불을 진행한 결제입니다. 관리자에게 문의해 주세요.");
                }
            } else {
                refund = refundRepository.save(new Refund(payment, payment.getAmount(), locked.getUsedPoint(), reason));
            }
            return new RefundWork(refund.getId(), payment.getId(), payment.getAmount(), payment.getPgPaymentKey());
        });

        // Phase 2: keep the original Toss idempotency key and unknown-result behavior.
        if (work.amount() > 0) {
            try {
                tossPaymentClient.cancel(work.paymentKey(), cancelReason, "refund-" + work.refundId());
            } catch (TossPaymentException e) {
                if (e.isUnknownResult()) {
                    throw new IllegalStateException("환불 결과를 확인하지 못했습니다. 잠시 후 다시 확인해 주세요.");
                }
                transactionTemplate.executeWithoutResult(tx -> {
                    orderStatusHistoryService.lockOrder(order.getId());
                    Refund current = refundRepository.findById(work.refundId()).orElseThrow();
                    entityManager.refresh(current);
                    if (current.getStatus() == RefundStatus.REQUESTED) {
                        current.markPgFailed();
                    }
                });
                throw new IllegalStateException("환불에 실패했습니다: " + e.getMessage());
            }
        }

        // Phase 3: payment, cancellation metadata and order history commit together.
        transactionTemplate.executeWithoutResult(tx -> {
            Orders locked = orderStatusHistoryService.lockOrder(order.getId());
            Refund current = refundRepository.findById(work.refundId()).orElseThrow();
            entityManager.refresh(current);
            if (current.getStatus() == RefundStatus.PG_CANCELED || current.getStatus() == RefundStatus.COMPLETED) {
                return;
            }
            if (current.getStatus() != RefundStatus.REQUESTED) {
                throw new IllegalStateException("환불 결과와 DB 상태의 관리자 확인이 필요합니다.");
            }
            validateRefundStatus(locked, reason);
            Payment payment = paymentRepository.findById(work.paymentId()).orElseThrow();
            entityManager.refresh(payment);
            if (payment.getStatus() != PaymentStatus.PAID) {
                throw new IllegalStateException("환불 결제 상태의 관리자 확인이 필요합니다.");
            }
            current.markPgCanceled();
            payment.markCanceled();
            OrderStatusActorType actorType = switch (reason) {
                case USER_CANCEL -> OrderStatusActorType.USER;
                case ADMIN_CANCEL -> OrderStatusActorType.ADMIN;
                case ROUND_FAILED -> OrderStatusActorType.SYSTEM;
            };
            Long actorUserId = switch (reason) {
                case USER_CANCEL -> locked.getUserId();
                case ADMIN_CANCEL -> adminUserId;
                case ROUND_FAILED -> null;
            };
            orderStatusHistoryService.recordCancellationWithHistory(locked, actorType, actorUserId, cancelReason);
        });

        // Phase 4: preserve C's point TODO. B will connect the real point API.
        transactionTemplate.executeWithoutResult(tx -> {
            orderStatusHistoryService.lockOrder(order.getId());
            Refund current = refundRepository.findById(work.refundId()).orElseThrow();
            entityManager.refresh(current);
            if (current.getStatus() == RefundStatus.PG_CANCELED) {
                current.markCompleted();
            }
        });
    }

    private void validateRefundStatus(Orders order, RefundReason reason) {
        OrderStatus status = order.getStatus();
        boolean allowed = switch (reason) {
            case USER_CANCEL -> status == OrderStatus.RECEIVED;
            case ADMIN_CANCEL -> status == OrderStatus.RECEIVED || status == OrderStatus.CONFIRMED || status == OrderStatus.READY;
            case ROUND_FAILED -> status == OrderStatus.RECEIVED || status == OrderStatus.CONFIRMED;
        };
        if (!allowed) {
            throw new IllegalStateException("현재 상태에서는 환불할 수 없습니다.");
        }
    }

    private record RefundWork(Long refundId, Long paymentId, int amount, String paymentKey) {}
}
