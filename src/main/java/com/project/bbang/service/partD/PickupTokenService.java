package com.project.bbang.service.partD;

import com.project.bbang.entity.partC.Orders;
import com.project.bbang.entity.partC.OrderItem;
import com.project.bbang.entity.partD.DeliveryRound;
import com.project.bbang.entity.partD.PickupToken;
import com.project.bbang.enums.OrderStatusActorType;
import com.project.bbang.enums.OrderStatus;
import com.project.bbang.repository.partC.OrderItemRepository;
import com.project.bbang.repository.partD.DeliveryRoundRepository;
import com.project.bbang.dto.partD.OrderResponse;
import com.project.bbang.exception.partD.*;
import com.project.bbang.repository.partC.OrderRepository;
import com.project.bbang.repository.partD.PickupTokenRepository;
import com.project.bbang.validator.partD.OrderAccessValidator;
import com.project.bbang.dto.partD.PickupTokenVerifyResponse;
import com.project.bbang.dto.partD.PickupTokenRecoveryResponse;
import com.project.bbang.repository.partD.OrderStatusHistoryRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class PickupTokenService {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final DeliveryRoundRepository deliveryRoundRepository;
    private final PickupTokenRepository pickupTokenRepository;
    private final OrderAccessValidator orderAccessValidator;
    private final OrderStatusHistoryService orderStatusHistoryService;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Transactional
    public String issueToken(String orderNumber, Long loginUserId) {
        // 로그인 검증
        orderAccessValidator.validateLogin(loginUserId);

        // 1. 주문번호로 Orders 조회
        // 존재하지 않으면 예외 발생
        Orders order = orderRepository.findByOrderNoForUpdate(orderNumber).orElseThrow(
                () -> new OrderNotFoundException(orderNumber + " 주문번호가 존재하지 않습니다.")
        );

        // 주문 소유자 null 검증
        if (order.getUserId() == null) {
            throw new ForbiddenException("주문 소유자가 지정되지 않았습니다.");
        }

        // 주문 소유권 검증
        orderAccessValidator.validateOrderOwner(loginUserId, order.getUserId());

        // 2. WAITING_PICKUP 상태인지 검증
        if (order.getStatus() != OrderStatus.WAITING_PICKUP) {
            throw new InvalidOrderStatusException("주문상태가 올바르지 않습니다.");
        }

        // 기존에 발급된 QR 토큰 조회
        List<PickupToken> existingTokens = pickupTokenRepository.findAllByOrder_Id(order.getId());

        // 발급시간 조회
        LocalDateTime createdAt = LocalDateTime.now();

        // 수령 마감 시간 검증
        DeliveryRound deliveryRound = validatePickupDeadline(order, createdAt);

        // 기존에 발급된 미사용·미만료 토큰 재사용
        for (PickupToken existingToken : existingTokens) {
            if (!existingToken.isUsed()
                    && !existingToken.isExpired(createdAt)) {
                return existingToken.getToken();
            }
        }

        // 3. UUID 토큰 생성
        String token = UUID.randomUUID().toString();

        // 4. 만료 시간 설정
        LocalDateTime expiresAt = deliveryRound.getPickupDeadline();

        // 5. PickupToken 객체 생성
        PickupToken pickupToken = new PickupToken(order, token, createdAt, expiresAt);

        // 6. Repository를 통해 DB 저장
        pickupTokenRepository.save(pickupToken);

        // 7. 생성한 토큰 반환
        return token;
    }

    @Transactional
    public PickupTokenVerifyResponse verifyToken(String token, Long loginUserId) {
        // 관리자 권한 검증
        orderAccessValidator.validateAdmin(loginUserId);

        // 1. 토큰을 이용하여 주문 Id 조회
        // 존재하지 않으면 사용자 정의 예외 발생
        Long orderId = pickupTokenRepository.findOrderIdByToken(token).orElseThrow(
                () -> new PickupTokenNotFoundException("존재하지 않는 픽업 토큰 입니다.")
        );

        // 2. 주문 조회 및 비관적 락 흭득
        Orders order = orderRepository.findByIdForUpdate(orderId).orElseThrow(
                () -> new OrderNotFoundException("존재하지 않는 주문번호 입니다.")
        );

        // 2-1 최신 토큰 조회 및 비관적 락 흭득
        PickupToken pickupToken = pickupTokenRepository.findByTokenForUpdate(token).orElseThrow(
                () -> new PickupTokenNotFoundException("존재하지 않는 픽업 토큰 입니다.")
        );

        // 3. 이미 사용한 토큰인지 검증
        if (pickupToken.isUsed()) {
            throw new PickupTokenAlreadyUsedException(
                    "이미 사용한 픽업 토큰입니다.");
        }
        // 4. 현재 시간 가져오기
        LocalDateTime now = LocalDateTime.now();

        // 수령 마감 시간 검증(신규 추가)
        validatePickupDeadline(order, now);

        // 5. 토큰 만료 여부 검증
        if (pickupToken.isExpired(now)) {
            throw new PickupTokenExpiredException("만료된 픽업 토큰입니다.");
        }

        // 6. 주문 상태 검증
        if (order.getStatus() != OrderStatus.WAITING_PICKUP) {
            throw new InvalidOrderStatusException("픽업 대기 상태의 주문만 수령할 수 있습니다.");
        }

        // C 주문 상품은 OrderItem에 있으므로 전체 상품을 확인한 뒤 수령 처리한다.
        List<OrderItem> items = orderItemRepository.findByOrderOrderByIdAsc(order);
        if (items.isEmpty()) {
            throw new InvalidOrderStatusException("주문 상품 정보가 없습니다.");
        }
        OrderResponse summary = OrderResponse.from(order, items);

        // 주문 상태 변경 및 이력 저장
        orderStatusHistoryService.changeStatusWithHistory(
                order,
                OrderStatus.PICKED_UP,
                OrderStatusActorType.ADMIN,
                loginUserId,
                "관리자 QR 상품 수령"
        );

        // QR 토큰 사용 처리
        pickupToken.markUsed(now);

        // 수령 결과 반환
        return new PickupTokenVerifyResponse(
                "상품 수령이 완료되었습니다.",
                order.getOrderNo(),
                summary.productName(),
                summary.quantity(),
                order.getStatus(),
                now
        );
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PickupTokenRecoveryResponse recoverPickupResult(String token, Long loginUserId){
        // 1. 관리자 권한 검증
        orderAccessValidator.validateAdmin(loginUserId);

        // 2. QR 인증 토큰 조회
        PickupToken pickupToken = pickupTokenRepository.findByToken(token)
                .orElseThrow(
                        () -> new PickupTokenNotFoundException(
                                "존재하지 않는 픽업 토큰 입니다."
                        )
                );

        // 3. 해당 토큰과 연결된 주문 조회
        Orders order = pickupToken.getOrder();

        // 4. 주문 상태 확인
        OrderStatus orderStatus = order.getStatus();

        // 5. 토큰 사용 여부 확인
        boolean tokenUsed = pickupToken.isUsed();

        // 6. 수령 완료 상태 변경 이력 건수 확인
        long pickupHistoryCount =
                orderStatusHistoryRepository
                        .countByOrder_IdAndNextStatus(
                                order.getId(),
                                OrderStatus.PICKED_UP
                        );

        // 7. 수령 완료 기록 정합성 판단
        boolean pickupConfirmed =
                orderStatus == OrderStatus.PICKED_UP
                        && tokenUsed
                        && pickupHistoryCount == 1;

        // 8. 복구 결과 결정
        PickupTokenRecoveryResponse.RecoveryStatus recoveryStatus =
                pickupConfirmed
                    ? PickupTokenRecoveryResponse.RecoveryStatus
                        .CONFIRMED_PICKED_UP
                    : PickupTokenRecoveryResponse.RecoveryStatus
                        .UNRESOLVED;

        // 9. 복구 조회 결과 반환
        return new PickupTokenRecoveryResponse(
                order.getOrderNo(),
                orderStatus,
                tokenUsed,
                pickupToken.getUsedAt(),
                pickupHistoryCount,
                recoveryStatus
        );
    }


    private DeliveryRound validatePickupDeadline(Orders order, LocalDateTime now) {
        // 배송 회차 객체 가져오기
        DeliveryRound deliveryRound = order.getDeliveryRoundId() == null
                ? null : deliveryRoundRepository.findById(order.getDeliveryRoundId()).orElse(null);

        // 배송 회차 존재 여부 검증
        if (deliveryRound == null) {
            throw new InvalidOrderStatusException("배송 회차가 지정되지 않았습니다.");
        }

        // 수령 마감 시간 가져오기
        LocalDateTime pickupDeadline = deliveryRound.getPickupDeadline();

        // 수령 마감 시간 존재 여부 검증
        if (pickupDeadline == null) {
            throw new InvalidOrderStatusException("수령 마감 시간이 설정되지 않았습니다.");
        }

        // 수령 마감 시간 경과 여부 검증
        if (deliveryRound.isPickupDeadlineReached(now)) {
            throw new InvalidOrderStatusException("상품 수령 마감 시간이 지났습니다.");
        }
        return deliveryRound;
    }

}
