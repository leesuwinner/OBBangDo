package com.project.bbang.service.partD;

import com.project.bbang.dto.partD.AdminShippingRoundResponse;
import com.project.bbang.dto.partD.OrderResponse;
import com.project.bbang.dto.partD.OrderStatusHistoryResponse;
import com.project.bbang.entity.partC.Orders;
import com.project.bbang.entity.partD.DeliveryRound;
import com.project.bbang.enums.OrderStatus;
import com.project.bbang.enums.OrderStatusActorType;
import com.project.bbang.exception.partD.*;
import com.project.bbang.repository.partC.OrderItemRepository;
import com.project.bbang.repository.partC.OrderRepository;
import com.project.bbang.repository.partD.DeliveryRoundRepository;
import com.project.bbang.validator.partD.OrderAccessValidator;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@AllArgsConstructor
public class ShippingOrderService {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final DeliveryRoundRepository deliveryRoundRepository;
    private final OrderAccessValidator orderAccessValidator;
    private final OrderStatusHistoryService orderStatusHistoryService;

    /* 주문조회 */
    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderNumber, Long loginUserId){

        Orders order = findOwnedOrder(orderNumber,loginUserId);

        return OrderResponse.from(order, orderItemRepository.findByOrderOrderByIdAsc(order));
    }

    /* 관리자 개별 주문 조회 */
    @Transactional(readOnly = true)
    public OrderResponse getAdminOrder(
            String orderNumber, Long loginUserId) {

        // 1. 관리자 권한 검증
        orderAccessValidator.validateAdmin(loginUserId);

        // 2. 주문번호로 주문 조회
        Orders order = orderRepository.findByOrderNo(orderNumber)
                .orElseThrow(
                        () -> new OrderNotFoundException(
                                "해당되는 주문번호가 없습니다."
                        )
                );

        // 3. DTO 변환 및 반환
        return OrderResponse.from(order, orderItemRepository.findByOrderOrderByIdAsc(order));
    }


    /* 관리자 배송 회차 목록 조회 */
    @Transactional(readOnly = true)
    public List<AdminShippingRoundResponse> getAdminShippingRounds(
            Long loginUserId) {

        // 1. 관리자 권한 검증
        orderAccessValidator.validateAdmin(loginUserId);

        // 2. 전체 배송 회차 ID 오름차순 조회
        List<DeliveryRound> rounds =
                deliveryRoundRepository.findAll(
                        Sort.by(Sort.Direction.ASC, "id")
                );

        // 3. 응답 DTO 목록 생성
        List<AdminShippingRoundResponse> responses = new ArrayList<>();

        // 4. 배송 회차 반복 처리
        for (DeliveryRound round : rounds) {

            // 5. 해당 회차의 주문 목록 조회
            List<Orders> orders =
                    orderRepository
                            .findAllByDeliveryRoundIdOrderByIdAsc(
                                    round.getId()
                            ).stream()
                            .filter(order -> order.getStatus() != OrderStatus.CANCELED)
                            .toList();

            // 6. 공통 주문 상태 판단
            OrderStatus commonStatus = resolveCommonStatus(orders);

            // 7. 일괄 변경 가능 상태 판단
            OrderStatus nextStatus = resolveNextRoundStatus(commonStatus);

            // 8. 응답 DTO 생성 및 목록 추가
            responses.add(
                    new AdminShippingRoundResponse(
                            round.getId(),
                            round.getDepartureDate(),
                            round.getDepartureTime(),
                            round.getPickupDeadline(),
                            orders.size(),
                            commonStatus,
                            nextStatus
                    )
            );
        }

        // 9. 최종 응답 목록 반환
        return responses;
    }


    /* 주문 이력 상태 조회 */
    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse> getOrderHistory(
            String orderNumber, Long loginUserId) {

        Orders order = findOwnedOrder(orderNumber,loginUserId);

        // 4. 이력 조회 Service 호출 및 반환
        return orderStatusHistoryService.getOrderHistory(order.getId());
    }

    /* 주문 상태 변화 */
    @Transactional
    public OrderResponse updateStatus(String orderNumber, OrderStatus nextStatus, Long loginUserId){
        orderAccessValidator.validateAdmin(loginUserId);
        // 주문 조회
            Orders order = orderRepository.findByOrderNoForUpdate(orderNumber)
                    .orElseThrow(
                            () -> new OrderNotFoundException("해당되는 주문번호가 없습니다.")
                    );
        // 추가 과제: 일반 API 에서 허용하지 않는 상태 검증
        if (nextStatus!=OrderStatus.CONFIRMED && nextStatus!=OrderStatus.READY &&
                nextStatus!=OrderStatus.DEPARTED && nextStatus!=OrderStatus.WAITING_PICKUP){
            throw new InvalidOrderStatusException("일반 상태 변경으로 처리할 수 없는 상태입니다.");
        }

        // 주문 상태 변경
            orderStatusHistoryService.changeStatusWithHistory(order,nextStatus, OrderStatusActorType.ADMIN,loginUserId,"관리자 개별 주문 상태 변경");

        // 변경된 주문 반환
            return OrderResponse.from(order, orderItemRepository.findByOrderOrderByIdAsc(order));

    }

    @Transactional
    public int updateRoundStatus(Long deliveryRoundId, OrderStatus nextStatus, Long loginUserId){
        // 관리자 권한 검증
        orderAccessValidator.validateAdmin(loginUserId);


        // 배송 회차 존재 여부 확인
        // 존재하지 않으면 사용자 정의 예외 발생
        if (!deliveryRoundRepository.existsById(deliveryRoundId)){
            throw new DeliveryRoundNotFoundException("해당 배송 회차가 존재하지 않습니다.");
        }

        // 일괄 변경 가능 상태 검증
        if (nextStatus!=OrderStatus.DEPARTED && nextStatus!=OrderStatus.WAITING_PICKUP) {
            throw new InvalidOrderStatusException(
                    "일괄 변경할 수 없는 주문 상태입니다.");
        }

        // 1. 해당 회차의 주문 ID 목록 조회
        List<Long> orderIds =orderRepository.findOrderIdsByDeliveryRoundId(deliveryRoundId);

        // 2. 주문 목록이 비어 있는지 검증
        if (orderIds.isEmpty()){
            throw new OrderNotFoundException("해당 배송 회차에 주문이 존재하지 않습니다.");
        }

        int updatedCount = 0;
        // 3. 주문 ID 반복
        for (Long orderId : orderIds){
            // 4. 주문 조회 및 비관적 락 흭득
            Orders order = orderRepository.findByIdForUpdate(orderId).orElseThrow(
                    ()->new OrderNotFoundException("해당되는 주문 번호가 존재하지 않습니다.")
            );

            // 5. 배송 회차 소속 여부 재검증
            if (!deliveryRoundId.equals(order.getDeliveryRoundId())){
                throw new InvalidOrderStatusException("해당 배송 회차에 속한 주문이 아닙니다.");
            }

            if (order.getStatus() == OrderStatus.CANCELED) {
                continue;
            }
            // 결제대기 및 다른 상태는 기존 전이 검증에 의해 거부되고 전체 롤백된다.
            orderStatusHistoryService.changeStatusWithHistory(order,nextStatus,OrderStatusActorType.ADMIN,loginUserId,"관리자 회차별 주문 상태 변경");
            updatedCount++;
        }

        // 4. 변경한 주문 건수 반환
        if (updatedCount == 0) {
            throw new OrderNotFoundException("해당 배송 회차에 변경할 주문이 존재하지 않습니다.");
        }
        return updatedCount;
    }

    @Transactional
    public int notPickedUpOrders(){
        // 현재 시간
        LocalDateTime now = LocalDateTime.now();

        // 미수령 대상 주문 ID 조회
        List<Long> orderIds = orderRepository.findUnpickedOrderIds(OrderStatus.WAITING_PICKUP,now);

        // 실제 변경 건수 초기화
        int count=0;

        // 주문 ID 반복
        for (Long orderId:orderIds){
            // 주문 조회 및 비관적 락 흭득
            Orders order = orderRepository.findByIdForUpdate(orderId).orElse(null);

            if (order==null){
                continue;
            }

            // 주문 상태 재검증 - 픽업대기 상태인가 아닌가 확인
            if(order.getStatus()!=OrderStatus.WAITING_PICKUP){
                continue;
            }

            // 배송회차 및 수령 마감 시간 재검증
            // 조건에 맞지 않으면 continue
            DeliveryRound deliveryRound = deliveryRoundRepository.findById(order.getDeliveryRoundId()).orElse(null);
            if (deliveryRound==null){
                continue;
            }
            LocalDateTime pickupDeadline = deliveryRound.getPickupDeadline();
            if(pickupDeadline ==null || pickupDeadline.isAfter(now)){
                continue;
            }
            // 미수령 상태 변경 및 이력 저장
            orderStatusHistoryService.changeStatusWithHistory(
                    order,
                    OrderStatus.NOT_PICKED_UP,
                    OrderStatusActorType.SYSTEM,
                    null,
                    "수령 마감 시간 초과로 미수령 자동 처리"
            );

            count++;
        }
        return count;
    }

    private OrderStatus resolveCommonStatus(List<Orders> orders) {
        // 1. 주문 목록이 비어 있는 경우
        if (orders.isEmpty()) {
            return null;
        }

        // 2. 첫 번째 주문의 상태를 비교 기준으로 저장
        OrderStatus firstStatus = orders.get(0).getStatus();

        // 3. 전체 주문의 상태 비교
        for (Orders order : orders) {
            // 하나라도 다른 상태가 존재하면
            // 공통 상태가 없는 것으로 판단
            if (order.getStatus() != firstStatus) {
                return null;
            }
        }

        // 4. 모든 주문의 상태가 동일하면 반환
        return firstStatus;
    }

    private OrderStatus resolveNextRoundStatus(
            OrderStatus commonStatus) {

        // 1. 모든 주문이 빵집 준비완료 상태인 경우
        if (commonStatus == OrderStatus.READY) {
            return OrderStatus.DEPARTED;
        }

        // 2. 모든 주문이 서울 출발 상태인 경우
        if (commonStatus == OrderStatus.DEPARTED) {
            return OrderStatus.WAITING_PICKUP;
        }

        // 3. 나머지 상태는 일괄 변경 불가
        return null;
    }

    private void validateOrderOwnership(Orders order, Long loginUserId){
        // 1. 주문 소유자 null 검증
        if (order.getUserId()==null){
            throw new ForbiddenException("주문 소유자가 지정되지 않았습니다.");
        }

        // 2. 주문 소유권 검증
        orderAccessValidator.validateOrderOwner(loginUserId,order.getUserId());
    }

    private Orders findOwnedOrder(
            String orderNumber, Long loginUserId) {

        // 1. 로그인 검증
        orderAccessValidator.validateLogin(loginUserId);

        // 2. 주문번호로 주문 조회
        Orders order = orderRepository.findByOrderNo(orderNumber)
        // 존재하지 않으면 기존 예외 발생
                .orElseThrow(
                        () -> new OrderNotFoundException("해당되는 주문번호가 없습니다.")
                );

        // 3. 공통 소유권 검증 메서드 호출
        validateOrderOwnership(order,loginUserId);

        // 4. 조회한 Orders 반환
        return order;
    }
}
