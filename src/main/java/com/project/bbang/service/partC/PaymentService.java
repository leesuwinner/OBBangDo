package com.project.bbang.service.partC;

import jakarta.persistence.PersistenceContext;

import jakarta.persistence.EntityManager;

import com.project.bbang.enums.OrderStatusActorType;

import com.project.bbang.service.partD.OrderStatusHistoryService;

import com.project.bbang.client.TossPaymentClient;
import com.project.bbang.client.TossPaymentException;
import com.project.bbang.dto.partC.PageResponse;
import com.project.bbang.dto.partC.payment.ConfirmRequest;
import com.project.bbang.dto.partC.payment.ConfirmResponse;
import com.project.bbang.dto.partC.payment.FailRequest;
import com.project.bbang.dto.partC.payment.PaymentResponse;
import com.project.bbang.dto.partC.payment.TossPaymentResponse;
import com.project.bbang.entity.partC.Orders;
import com.project.bbang.entity.partC.Payment;
import com.project.bbang.entity.partC.Refund;
import com.project.bbang.enums.OrderStatus;
import com.project.bbang.enums.PaymentStatus;
import com.project.bbang.repository.partC.OrderRepository;
import com.project.bbang.repository.partC.PaymentRepository;
import com.project.bbang.repository.partC.RefundRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// 결제 승인·실패·내역
//
// 결제 흐름
//   프론트: 주문 생성 → 토스 결제창 → successUrl로 paymentKey·orderId·amount 받음 → POST /api/payments/confirm
//   서버(confirm): 주문·금액 검증 → APPROVING 저장(커밋) → 토스 승인 API → PAID + 주문접수 + 장바구니 비우기(커밋)
//   승인 API가 에러를 주면 조회 API로 다시 확인, 응답을 못 받으면 APPROVING으로 남기고 PaymentRecheckScheduler가 정리
//
// confirm에 @Transactional을 안 붙이는 이유는 RefundService와 같음
// 토스 승인은 DB로 되돌릴 수 없는 바깥 일이라, 단계마다 커밋해서 어디까지 했는지 기록을 남김
@Service
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final RefundRepository refundRepository;
    private final CartService cartService;
    private final TossPaymentClient tossPaymentClient;
    private final TransactionTemplate transactionTemplate;
    private final OrderStatusHistoryService orderStatusHistoryService;
    @PersistenceContext
    private EntityManager entityManager;

    public PaymentService(PaymentRepository paymentRepository, OrderRepository orderRepository, RefundRepository refundRepository,
                          CartService cartService, TossPaymentClient tossPaymentClient, PlatformTransactionManager transactionManager,
                          OrderStatusHistoryService orderStatusHistoryService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.refundRepository = refundRepository;
        this.cartService = cartService;
        this.tossPaymentClient = tossPaymentClient;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.orderStatusHistoryService = orderStatusHistoryService;
    }

    // 결제 승인
    public ConfirmResponse confirm(Long userId, ConfirmRequest request) {
        Orders order = findMyOrder(userId, request.orderId());
        int payAmount = order.getTotalAmount() - order.getUsedPoint();

        // 같은 결제 키로 또 들어온 경우 (성공 페이지 새로고침 등) → 토스를 다시 부르지 않음
        if (request.paymentKey() != null) {
            Optional<Payment> existing = paymentRepository.findByPgPaymentKey(request.paymentKey());
            if (existing.isPresent()) {
                Payment payment = existing.get();
                if (payment.getStatus() == PaymentStatus.PAID) {
                    return ConfirmResponse.success(order.getOrderNo(), payment.getAmount(), payment.getMethod(), payment.getApprovedAt());
                }
                return ConfirmResponse.fail(order.getOrderNo(), payment.getAmount(), "이미 처리된 결제입니다. 주문 내역을 확인해 주세요.");
            }
        }

        // 결제대기 상태인 주문만 결제할 수 있음
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return ConfirmResponse.fail(order.getOrderNo(), payAmount,
                    "결제할 수 없는 주문입니다. (" + order.getStatus().getDescription() + ")");
        }

        // 전액 포인트 결제: 결제할 금액이 0원이면 토스를 거치지 않음
        if (payAmount == 0) {
            return confirmPointOnly(order);
        }

        if (request.paymentKey() == null || request.paymentKey().isBlank()) {
            throw new IllegalArgumentException("결제 키가 없습니다.");
        }

        // 1. 금액 검증: 프론트가 보낸 금액(=토스 결제창에서 인증한 금액)과 우리가 계산한 금액이 같아야 함
        //    다르면 누군가 금액을 조작한 것 → 토스 승인을 부르지 않음 (승인 전이라 돈은 안 빠져나감)
        //    예외를 던지지 않고 FAILED 기록을 남긴 뒤 실패 응답을 돌려줌 (예외면 기록까지 롤백될 수 있어서)
        if (request.amount() != payAmount) {
            paymentRepository.save(new Payment(order, request.paymentKey(), request.amount(), PaymentStatus.FAILED));
            return ConfirmResponse.fail(order.getOrderNo(), request.amount(), "결제 금액이 주문 금액과 다릅니다.");
        }

        // 시크릿 키가 없으면 승인을 부를 수 없음 → 기록을 남기기 전에 막음
        // (기록부터 남기면 APPROVING이 쓸데없이 쌓이고, 같은 결제 키로 다시 시도할 수도 없게 됨)
        if (!tossPaymentClient.isConfigured()) {
            return ConfirmResponse.fail(order.getOrderNo(), payAmount, "결제 설정이 끝나지 않았습니다. 서버의 TOSS_SECRET_KEY를 확인해 주세요.");
        }

        // 2. 승인 직전 기록 (save가 끝나면 바로 커밋됨)
        //    토스 승인 중에 서버가 죽어도 "승인하려던 결제"가 DB에 남아서 나중에 찾을 수 있음
        Payment payment = transactionTemplate.execute(tx -> {
            Orders locked = orderStatusHistoryService.lockOrder(order.getId());
            if (locked.getStatus() != OrderStatus.PENDING_PAYMENT
                    || !paymentRepository.findAllByOrderAndStatus(locked, PaymentStatus.APPROVING).isEmpty()) {
                throw new IllegalStateException("결제 진행 중이거나 주문 상태가 변경되었습니다.");
            }
            return paymentRepository.save(new Payment(locked, request.paymentKey(), payAmount, PaymentStatus.APPROVING));
        });

        // 3. 토스 승인 API
        TossPaymentResponse toss;
        try {
            toss = tossPaymentClient.confirm(request.paymentKey(), order.getOrderNo(), payAmount);
        } catch (TossPaymentException e) {
            if (e.isUnknownResult()) {
                // 응답을 못 받음: 승인됐는지 모름 → APPROVING으로 남겨 둠 (PaymentRecheckScheduler가 나중에 조회해서 정리)
                return ConfirmResponse.fail(order.getOrderNo(), payAmount, "결제 결과를 확인하는 중입니다. 잠시 후 주문 내역을 확인해 주세요.");
            }
            // 토스가 에러로 응답해도 실제로는 승인됐을 수 있음 (예: 이미 처리된 결제) → 조회 API로 한 번 더 확인
            return checkByQuery(order, payment, payAmount, e.getMessage());
        }

        // 4. 승인 응답 확인
        //    가상계좌처럼 입금을 기다리는 결제는 DONE이 아님 → 오빵도는 바로 결제되는 수단만 받음
        if (!"DONE".equals(toss.status())) {
            rejectUnfinishedPayment(payment);
            return ConfirmResponse.fail(order.getOrderNo(), payAmount, "바로 결제되는 수단(카드·간편결제·계좌이체 등)으로 다시 결제해 주세요.");
        }

        // 5. 승인 성공 → 결제 완료 처리
        LocalDateTime approvedAt = toLocalDateTime(toss.approvedAt());
        completePayment(order, payment, toss.method(), approvedAt);
        return ConfirmResponse.success(order.getOrderNo(), payAmount, toss.method(), approvedAt);
    }

    // 결제 실패 기록 (결제창에서 취소했거나 카드 인증이 실패한 경우)
    // 주문은 결제대기 그대로 → 같은 주문번호로 다시 결제할 수 있음
    public void fail(Long userId, FailRequest request) {
        Orders order = findMyOrder(userId, request.orderId());
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return; // 이미 결제됐거나 취소된 주문이면 기록하지 않음
        }
        // 결제창 단계에서 실패하면 paymentKey를 못 받아서 null로 저장
        paymentRepository.save(new Payment(order, null, order.getTotalAmount() - order.getUsedPoint(), PaymentStatus.FAILED));
    }

    // 내 주문의 결제·환불 내역
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPayments(Long userId, String orderNo) {
        Orders order = findMyOrder(userId, orderNo);
        return toResponses(paymentRepository.findByOrderOrderByIdAsc(order));
    }

    // 관리자 결제 내역 (결제·환불 건 전체, 최신부터)
    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> getAllPayments(int page, int size) {
        Page<Payment> result = paymentRepository.findAllBy(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new PageResponse<>(toResponses(result.getContent()), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    // 오래 남은 승인 중(APPROVING) 결제 정리. PaymentRecheckScheduler가 주기적으로 부름
    // 승인 API 응답을 못 받았거나, 승인 직후 서버가 죽은 결제가 여기 해당함
    // 결제마다 토스 조회 API로 실제 상태를 확인해서 PAID(완료) 또는 FAILED(실패)로 바꿈
    // 정리한 건수를 돌려줌 (확인이 안 된 결제는 다음 주기에 다시 봄)
    public int recheckApprovingPayments(LocalDateTime olderThan) {
        List<Payment> targets = paymentRepository.findByStatusAndCreatedAtBefore(PaymentStatus.APPROVING, olderThan);
        int resolved = 0;
        for (Payment payment : targets) {
            // 한 건이 실패해도 나머지는 계속 처리
            try {
                if (recheck(payment)) {
                    resolved++;
                }
            } catch (RuntimeException e) {
                // 다음 주기에 다시 시도
            }
        }
        return resolved;
    }

    // ==================== 내부 ====================

    // 승인 API가 에러로 응답했을 때: 조회 API로 실제로 승인됐는지 확인
    private ConfirmResponse checkByQuery(Orders order, Payment payment, int payAmount, String failMessage) {
        TossPaymentResponse toss;
        try {
            toss = tossPaymentClient.getPayment(payment.getPgPaymentKey());
        } catch (TossPaymentException e) {
            if (e.isUnknownResult()) {
                // 조회도 응답을 못 받음 → APPROVING으로 남겨 두고 스케줄러가 다시 확인
                return ConfirmResponse.fail(order.getOrderNo(), payAmount, "결제 결과를 확인하는 중입니다. 잠시 후 주문 내역을 확인해 주세요.");
            }
            // 토스에 그런 결제가 없음 → 승인 안 됨
            payment.markFailed();
            paymentRepository.save(payment);
            return ConfirmResponse.fail(order.getOrderNo(), payAmount, failMessage);
        }

        if (isApproved(toss, order, payAmount)) {
            // 실제로는 승인돼 있음 → 결제 완료로 처리
            LocalDateTime approvedAt = toLocalDateTime(toss.approvedAt());
            completePayment(order, payment, toss.method(), approvedAt);
            return ConfirmResponse.success(order.getOrderNo(), payAmount, toss.method(), approvedAt);
        }
        if ("DONE".equals(toss.status())) {
            // 승인은 됐는데 주문번호·금액이 안 맞음 → 함부로 실패 처리하지 않고 APPROVING으로 남겨 관리자가 확인
            return ConfirmResponse.fail(order.getOrderNo(), payAmount, "결제 확인이 필요합니다. 고객센터로 문의해 주세요.");
        }
        payment.markFailed();
        paymentRepository.save(payment);
        return ConfirmResponse.fail(order.getOrderNo(), payAmount, failMessage);
    }

    // APPROVING 결제 하나 정리. 상태를 바꿨으면 true
    private boolean recheck(Payment payment) {
        if (payment.getPgPaymentKey() == null) {
            return false; // 토스를 거치지 않은 결제(전액 포인트)는 조회할 게 없음
        }
        Orders order = payment.getOrder();
        TossPaymentResponse toss;
        try {
            toss = tossPaymentClient.getPayment(payment.getPgPaymentKey());
        } catch (TossPaymentException e) {
            if (e.isUnknownResult()) {
                return false; // 이번에도 응답 없음 → 다음 주기에
            }
            payment.markFailed(); // 토스에 없는 결제 → 승인 안 됨
            paymentRepository.save(payment);
            return true;
        }

        int payAmount = order.getTotalAmount() - order.getUsedPoint();
        if (isApproved(toss, order, payAmount)) {
            if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                // 그사이 다른 결제로 이미 결제됐거나 취소된 주문 → 이중 결제일 수 있어서 관리자가 확인
                return false;
            }
            completePayment(order, payment, toss.method(), toLocalDateTime(toss.approvedAt()));
            return true;
        }
        if (isFinished(toss.status())) {
            // 토스에서 결제가 끝났는데 승인 상태가 아님 (만료, 중단, 취소) → 실패
            payment.markFailed();
            paymentRepository.save(payment);
            return true;
        }
        return false; // 아직 진행 중(READY, IN_PROGRESS 등) 또는 금액 불일치 → 다음 주기에 다시 보거나 관리자가 확인
    }

    // 토스 결제가 이 주문의 이 금액으로 승인 완료(DONE)됐는지
    private boolean isApproved(TossPaymentResponse toss, Orders order, int payAmount) {
        return toss != null
                && "DONE".equals(toss.status())
                && order.getOrderNo().equals(toss.orderId())
                && toss.totalAmount() == payAmount;
    }

    // 더 이상 승인될 수 없는 토스 결제 상태
    private boolean isFinished(String tossStatus) {
        return "ABORTED".equals(tossStatus) || "EXPIRED".equals(tossStatus) || "CANCELED".equals(tossStatus);
    }

    // 바로 결제되지 않는 수단(가상계좌 등)으로 승인된 결제: 실패로 기록하고 토스에서도 취소 시도
    private void rejectUnfinishedPayment(Payment payment) {
        payment.markFailed();
        paymentRepository.save(payment);
        try {
            tossPaymentClient.cancel(payment.getPgPaymentKey(), "지원하지 않는 결제수단", "unsupported-" + payment.getId());
        } catch (RuntimeException e) {
            // 취소가 안 돼도 입금 전이라 돈은 빠져나가지 않음. 관리자가 토스 상점관리자에서 확인
        }
    }

    // 토스 시각 "2026-12-09T13:10:00+09:00" → LocalDateTime. 값이 없으면 지금 시각
    private LocalDateTime toLocalDateTime(String tossTime) {
        if (tossTime == null || tossTime.isBlank()) {
            return LocalDateTime.now();
        }
        return OffsetDateTime.parse(tossTime).toLocalDateTime();
    }

    // 전액 포인트 결제: 결제 키 없이 POINT로 바로 완료
    private ConfirmResponse confirmPointOnly(Orders order) {
        Payment payment = new Payment(order, null, 0, PaymentStatus.APPROVING);
        LocalDateTime now = LocalDateTime.now();
        completePayment(order, payment, "POINT", now);
        return ConfirmResponse.success(order.getOrderNo(), 0, "POINT", now);
    }

    // 결제 완료 처리: 결제 PAID + 주문 RECEIVED(주문접수) + 장바구니 비우기를 한 트랜잭션으로
    // 셋 중 하나라도 실패하면 셋 다 롤백 → 결제는 APPROVING으로 남음(스케줄러가 정리할 대상)
    private void completePayment(Orders order, Payment payment, String method, LocalDateTime approvedAt) {
        transactionTemplate.executeWithoutResult(status -> {
            Orders locked = orderStatusHistoryService.lockOrder(order.getId());
            Payment current = payment;
            if (payment.getId() != null) {
                current = paymentRepository.findById(payment.getId()).orElseThrow();
                entityManager.refresh(current);
                if (current.getStatus() == PaymentStatus.PAID) {
                    return; // Already finalized; never append the same history twice.
                }
                if (current.getStatus() != PaymentStatus.APPROVING) {
                    throw new IllegalStateException("승인 중인 결제가 아닙니다.");
                }
            } else if (!paymentRepository.findAllByOrderAndStatus(locked, PaymentStatus.APPROVING).isEmpty()) {
                throw new IllegalStateException("이미 진행 중인 결제가 있습니다.");
            }
            if (locked.getStatus() != OrderStatus.PENDING_PAYMENT) {
                throw new IllegalStateException("결제 완료 처리 중 주문 상태가 변경되었습니다. 관리자 확인이 필요합니다.");
            }
            current.markPaid(method, approvedAt);
            paymentRepository.save(current);
            orderStatusHistoryService.changeStatusWithHistory(locked, OrderStatus.RECEIVED,
                    OrderStatusActorType.SYSTEM, null, "결제 승인 완료");
            // CartService는 다른 빈이라 @Transactional이 적용되고, 지금 트랜잭션에 같이 묶임
            cartService.clearCart(order.getUserId());

            // TODO(병합): B의 포인트 API - 사용 포인트(usedPoint) 차감, 적립 포인트(earnPoint) 적립. orderNo를 멱등 키로
            // TODO(병합): A의 회차 수량 확보·확정 판정 호출 (최대 수량이 차면 A가 조기 확정)
        });
    }

    // 주문 찾기 + 내 주문인지 확인
    private Orders findMyOrder(Long userId, String orderNo) {
        Orders order = orderRepository.findByOrderNo(orderNo).orElseThrow(
                () -> new IllegalArgumentException("주문을 찾을 수 없습니다. orderNo=" + orderNo)
        );
        if (!order.getUserId().equals(userId)) {
            throw new IllegalArgumentException("주문을 찾을 수 없습니다. orderNo=" + orderNo);
        }
        return order;
    }

    // 결제 목록 → 응답 목록. 환불은 한 번에 조회해서 결제 ID로 짝지음(N+1 방지)
    private List<PaymentResponse> toResponses(List<Payment> payments) {
        Map<Long, Refund> refundByPaymentId = new HashMap<>();
        if (!payments.isEmpty()) {
            for (Refund refund : refundRepository.findByPaymentIn(payments)) {
                refundByPaymentId.put(refund.getPayment().getId(), refund);
            }
        }

        List<PaymentResponse> responses = new ArrayList<>();
        for (Payment payment : payments) {
            Refund refund = refundByPaymentId.get(payment.getId());
            responses.add(new PaymentResponse(
                    payment.getId(),
                    payment.getOrder().getOrderNo(),
                    payment.getMethod(),
                    payment.getAmount(),
                    payment.getStatus().name(),
                    payment.getStatus().getDescription(),
                    payment.getApprovedAt(),
                    payment.getCreatedAt(),
                    refund == null ? null : refund.getAmount(),
                    refund == null ? null : refund.getStatus().name(),
                    refund == null ? null : refund.getUpdatedAt()
            ));
        }
        return responses;
    }
}
