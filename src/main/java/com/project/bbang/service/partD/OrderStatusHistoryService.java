package com.project.bbang.service.partD;

import jakarta.persistence.LockModeType;

import jakarta.persistence.PersistenceContext;

import jakarta.persistence.EntityManager;

import com.project.bbang.enums.RefundStatus;

import com.project.bbang.enums.PaymentStatus;

import com.project.bbang.repository.partC.RefundRepository;

import com.project.bbang.repository.partC.PaymentRepository;

import com.project.bbang.repository.partC.OrderRepository;


import com.project.bbang.dto.partD.OrderStatusHistoryResponse;
import com.project.bbang.entity.partC.Orders;
import com.project.bbang.enums.OrderStatus;
import com.project.bbang.entity.partD.OrderStatusHistory;
import com.project.bbang.enums.OrderStatusActorType;
import com.project.bbang.repository.partD.OrderStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import com.project.bbang.exception.partD.InvalidOrderStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OrderStatusHistoryService {
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    @PersistenceContext
    private EntityManager entityManager;

    // C/D use the same order row lock. Refresh also handles an already managed entity.
    @Transactional(propagation = Propagation.MANDATORY)
    public Orders lockOrder(Long orderId) {
        Orders order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("주문을 찾을 수 없습니다."));
        entityManager.refresh(order, LockModeType.PESSIMISTIC_WRITE);
        return order;
    }

    @Transactional
    public boolean cancelPendingOrder(Long orderId, OrderStatusActorType actorType,
                                      Long actorUserId, String reason) {
        Orders order = lockOrder(orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT
                || !paymentRepository.findAllByOrderAndStatus(order, PaymentStatus.APPROVING).isEmpty()) {
            return false;
        }
        recordCancellationWithHistory(order, actorType, actorUserId, reason);
        return true;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordCancellationWithHistory(Orders order, OrderStatusActorType actorType,
                                              Long actorUserId, String reason) {
        OrderStatus previous = order.getStatus();
        if (previous != OrderStatus.PENDING_PAYMENT && previous != OrderStatus.RECEIVED
                && previous != OrderStatus.CONFIRMED && previous != OrderStatus.READY) {
            throw new IllegalStateException("현재 상태에서는 주문을 취소할 수 없습니다.");
        }
        order.recordCancel(reason);
        orderStatusHistoryRepository.save(new OrderStatusHistory(order, previous,
                OrderStatus.CANCELED, order.getCanceledAt(), actorType, actorUserId, reason));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    // 상태변경과 이력 저장이 기존 트랜잭션 안에서 이루어지도록 강제하기 위함, 단, 비관적 락 까지 보장X
    public void changeStatusWithHistory(Orders order,
                                        OrderStatus nextStatus,
                                        OrderStatusActorType actorType,
                                        Long actorUserId,
                                        String reason){
        // 1. 변경 이전 상태 보관
        OrderStatus previousStatus = order.getStatus();

        // C의 Orders.changeStatus에는 전이 검증이 없으므로 기존 D의 규칙을 여기서 보존한다.
        boolean allowed =
                (previousStatus == OrderStatus.PENDING_PAYMENT && nextStatus == OrderStatus.RECEIVED)
                || (previousStatus == OrderStatus.RECEIVED && nextStatus == OrderStatus.CONFIRMED)
                || (previousStatus == OrderStatus.CONFIRMED && nextStatus == OrderStatus.READY)
                || (previousStatus == OrderStatus.READY && nextStatus == OrderStatus.DEPARTED)
                || (previousStatus == OrderStatus.DEPARTED && nextStatus == OrderStatus.WAITING_PICKUP)
                || (previousStatus == OrderStatus.WAITING_PICKUP
                    && (nextStatus == OrderStatus.PICKED_UP || nextStatus == OrderStatus.NOT_PICKED_UP));
        if (!allowed) {
            throw new InvalidOrderStatusException("변경할 수 없는 주문 상태입니다.");
        }
        // A pending external refund must not race with shipping or pickup.
        if (!refundRepository.findByPayment_Order_IdAndStatus(order.getId(), RefundStatus.REQUESTED).isEmpty()
                || !refundRepository.findByPayment_Order_IdAndStatus(order.getId(), RefundStatus.PG_FAILED).isEmpty()) {
            throw new InvalidOrderStatusException("환불 처리 중이거나 환불 확인이 필요한 주문은 상태를 변경할 수 없습니다.");
        }
        order.changeStatus(nextStatus);

        // 3. 변경 시간 기록
        LocalDateTime now = LocalDateTime.now();

        // 4. OrderStatusHistory 객체 생성
        OrderStatusHistory history = new OrderStatusHistory(order, previousStatus, nextStatus, now, actorType,actorUserId,reason);

        // 5. 이력 저장
        orderStatusHistoryRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse> getOrderHistory(Long orderId){
        List<OrderStatusHistory> histories =
                orderStatusHistoryRepository
                        .findByOrder_IdOrderByChangedAtAscIdAsc(orderId);

        return histories.stream()
                .map(OrderStatusHistoryResponse::from)
                .toList();
    }
}
