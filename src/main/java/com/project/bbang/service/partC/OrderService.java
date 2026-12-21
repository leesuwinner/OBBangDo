package com.project.bbang.service.partC;

import com.project.bbang.enums.OrderStatusActorType;

import com.project.bbang.service.partD.OrderStatusHistoryService;
import com.project.bbang.service.partA.RoundValidator; // [회차 통일]

import com.project.bbang.dto.partC.PageResponse;
import com.project.bbang.dto.partC.order.CancelOrderRequest;
import com.project.bbang.dto.partC.order.CreateOrderRequest;
import com.project.bbang.dto.partC.order.CreateOrderResponse;
import com.project.bbang.dto.partC.order.OrderDetailResponse;
import com.project.bbang.dto.partC.order.OrderItemResponse;
import com.project.bbang.dto.partC.order.OrderSummaryResponse;
import com.project.bbang.dto.partC.order.RoundOrderSum;
import com.project.bbang.dto.partC.order.RoundRefundResponse;
import com.project.bbang.entity.partC.Cart;
import com.project.bbang.entity.partC.CartItem;
import com.project.bbang.entity.partC.OrderItem;
import com.project.bbang.entity.partC.Orders;
import com.project.bbang.entity.partA.Product;
import com.Portfolio.OBBangDo.entity.User;
import com.project.bbang.enums.OrderStatus;
import com.project.bbang.enums.PaymentStatus;
import com.project.bbang.enums.RefundReason;
import com.project.bbang.repository.partC.CartItemRepository;
import com.project.bbang.repository.partC.CartRepository;
import com.project.bbang.repository.partC.OrderItemRepository;
import com.project.bbang.repository.partC.OrderRepository;
import com.project.bbang.repository.partC.PaymentRepository;
import com.Portfolio.OBBangDo.repository.UserRepository;
import com.project.bbang.util.OrderNoGenerator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {
    // 결제가 끝나서 "살아 있는" 주문 상태들 (회차 합계에 들어가는 주문)
    private static final List<OrderStatus> PAID_STATUSES = List.of(
            OrderStatus.RECEIVED, OrderStatus.CONFIRMED, OrderStatus.READY,
            OrderStatus.DEPARTED, OrderStatus.WAITING_PICKUP, OrderStatus.PICKED_UP, OrderStatus.NOT_PICKED_UP);

    // 포인트 적립률(%). 최종 결제 금액(총액 - 사용 포인트) 기준, 소수점은 버림
    private static final int EARN_RATE_PERCENT = 5;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final RefundService refundService;
    private final PaymentRepository paymentRepository;
    private final OrderStatusHistoryService orderStatusHistoryService;
    private final RoundValidator roundValidator; // [회차 통일] A 회차 검증

    public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository, CartRepository cartRepository,
                        CartItemRepository cartItemRepository, UserRepository userRepository, RefundService refundService,
                        PaymentRepository paymentRepository, OrderStatusHistoryService orderStatusHistoryService,
                        RoundValidator roundValidator) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.refundService = refundService;
        this.paymentRepository = paymentRepository;
        this.orderStatusHistoryService = orderStatusHistoryService;
        this.roundValidator = roundValidator;
    }

    // ==================== 수수료 계산 (장바구니·주문 공통) ====================

    // 수수료율: 기본 12%, 5만 원 이상 9%, 10만 원 이상 6%
    public static int calculateFeeRate(int itemsAmount) {
        if (itemsAmount >= 100000) {
            return 6;
        }
        else if (itemsAmount >= 50000) {
            return 9;
        }
        return 12;
    }

    // 총액 = 빵 값 + 수수료 (수수료는 원 단위 버림)
    public static int calculateTotalAmount(int itemsAmount) {
        return itemsAmount + itemsAmount * calculateFeeRate(itemsAmount) / 100;
    }

    // ==================== 고객 ====================

    // 주문 생성: 장바구니 → 금액 계산 → 주문·주문상품 저장. 상태는 PENDING_PAYMENT(결제대기)
    // 장바구니는 여기서 비우지 않음. 결제가 성공해야 비움(결제 실패하면 다시 주문할 수 있게)
    @Transactional
    public CreateOrderResponse createOrder(Long userId, CreateOrderRequest request) {
        Cart cart = cartRepository.findByUserId(userId).orElseThrow(
                () -> new IllegalStateException("회원의 장바구니가 없습니다. userId=" + userId)
        );
        List<CartItem> cartItems = cartItemRepository.findByCartOrderByIdAsc(cart);
        if (cartItems.isEmpty()) {
            throw new IllegalStateException("장바구니가 비어 있습니다.");
        }

        // [회차 통일] A 회차 검증: 있는 회차인지, 모집 중(OPEN)이고 마감 전인지. 아니면 409
        // (남은 수량 검사는 아직 없음: round_stock.orderedQty를 올리는 코드가 없어서)
        roundValidator.requireOpenRound(request.deliveryRoundId());

        // 1. 금액 계산. 가격은 프론트가 보낸 값이 아니라 지금 상품 테이블의 가격으로 계산
        int itemsAmount = 0;
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            if (!product.isIs_active() || product.isIs_sold_out()) {
                throw new IllegalStateException("주문할 수 없는 상품이 있습니다: " + product.getName());
            }
            itemsAmount += product.getPrice() * cartItem.getQuantity();
        }
        int feeRate = calculateFeeRate(itemsAmount);
        int totalAmount = calculateTotalAmount(itemsAmount);

        // 2. 포인트 확인
        int usedPoint = request.usedPoint();
        if (usedPoint > totalAmount) {
            throw new IllegalArgumentException("사용 포인트가 결제 금액보다 많습니다.");
        }
        User user = userRepository.findById(userId).orElseThrow(
                () -> new IllegalStateException("회원이 없습니다. userId=" + userId)
        );
        // TODO(병합): B의 포인트 잔액 조회로 교체
        if (usedPoint > user.getPointBalance()) {
            throw new IllegalArgumentException("보유 포인트가 부족합니다.");
        }
        // 적립 예정 포인트 = 최종 결제 금액의 5% (정수 나눗셈이라 소수점은 자동으로 버려짐)
        int earnPoint = (totalAmount - usedPoint) * EARN_RATE_PERCENT / 100;

        // 3. 예전에 만들다 만 결제대기 주문 정리
        //    결제하기를 누를 때마다 새 주문이 생겨서, 결제창을 닫고 다시 누르면 옛 주문이 결제대기로 쌓임
        //    → 결제 중(APPROVING)이 아닌 옛 결제대기 주문은 "새 주문으로 대체"로 취소
        cancelOldPendingOrders(userId);

        // 4. 주문 저장 (주문번호는 겹치지 않을 때까지 다시 만듦)
        String orderNo = generateUniqueOrderNo();
        Orders order = orderRepository.save(new Orders(
                orderNo, userId, request.deliveryRoundId(), itemsAmount, feeRate, totalAmount, usedPoint, earnPoint));

        // 5. 주문상품 저장. 상품명·가격은 지금 값을 복사(스냅샷) → 나중에 상품 가격이 바뀌어도 주문은 그대로
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            orderItems.add(new OrderItem(order, product.getId(), product.getName(), product.getPrice(), cartItem.getQuantity()));
        }
        orderItemRepository.saveAll(orderItems);

        return new CreateOrderResponse(orderNo, makeOrderName(orderItems), totalAmount, usedPoint, totalAmount - usedPoint);
    }

    // 내 주문 상세 (결제 완료 화면 등)
    @Transactional(readOnly = true)
    public OrderDetailResponse getOrder(Long userId, String orderNo) {
        Orders order = findMyOrder(userId, orderNo);
        return toDetail(order);
    }

    // [B] 내 주문 목록 (최신 주문부터). 관리자 목록과 같은 한 줄 모양(OrderSummaryResponse)을 씀
    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> getMyOrders(Long userId) {
        List<OrderSummaryResponse> result = new ArrayList<>();
        for (Orders order : orderRepository.findByUserIdOrderByIdDesc(userId)) {
            result.add(toSummary(order));
        }
        return result;
    }

    // 고객 직접 취소
    // 결제 전(PENDING_PAYMENT)이면 그냥 취소, 결제 후(RECEIVED)면 전액 환불 후 취소
    // 회차가 확정(CONFIRMED)된 뒤에는 고객이 취소할 수 없음
    // @Transactional을 일부러 안 붙임: 환불은 토스 API를 부르는 단계마다 따로 커밋해야 해서 RefundService가 직접 관리
    public OrderDetailResponse cancelOrder(Long userId, String orderNo, CancelOrderRequest request) {
        Orders order = findMyOrder(userId, orderNo);
        String reason = isBlank(request.reason()) ? "고객 요청" : request.reason();

        // TODO(병합): A의 회차 마감 시각 확인 (마감 뒤에는 RECEIVED여도 취소 불가)
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            if (!orderStatusHistoryService.cancelPendingOrder(order.getId(), OrderStatusActorType.USER, userId, reason)) {
                throw new IllegalStateException("결제 진행 중이거나 주문 상태가 변경되었습니다.");
            }
        } else if (order.getStatus() == OrderStatus.RECEIVED) {
            refundService.refundOrder(order, RefundReason.USER_CANCEL, reason);
        } else {
            throw new IllegalStateException("지금 상태(" + order.getStatus().getDescription() + ")에서는 취소할 수 없습니다.");
        }
        return getOrder(userId, orderNo);
    }

    // ==================== 관리자 ====================

    // 관리자 주문 목록·검색. 조건은 모두 선택. 최신 주문부터
    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> searchOrders(OrderStatus status, Long roundId, String orderNo,
                                                           LocalDate from, LocalDate to, int page, int size) {
        LocalDateTime fromTime = (from == null) ? null : from.atStartOfDay();
        LocalDateTime toTime = (to == null) ? null : to.plusDays(1).atStartOfDay(); // to 날짜 하루 전체 포함
        String orderNoCondition = isBlank(orderNo) ? null : orderNo.trim();

        Page<Orders> result = orderRepository.search(status, roundId, orderNoCondition, fromTime, toTime,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));

        List<OrderSummaryResponse> content = new ArrayList<>();
        for (Orders order : result.getContent()) {
            content.add(toSummary(order));
        }
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    // 주문 한 건 → 목록의 한 줄 (관리자 목록·내 주문 목록 같이 씀)
    private OrderSummaryResponse toSummary(Orders order) {
        return new OrderSummaryResponse(
                order.getOrderNo(),
                order.getUserId(),
                order.getDeliveryRoundId(),
                order.getStatus().name(),
                order.getStatus().getDescription(),
                order.getTotalAmount(),
                order.getUsedPoint(),
                order.getTotalAmount() - order.getUsedPoint(),
                order.getCreatedAt()
        );
    }

    // 관리자 주문 상세 (내 것인지 확인하지 않음)
    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderForAdmin(String orderNo) {
        return toDetail(findOrder(orderNo));
    }

    // 관리자 취소: 서울 출발 전까지, 사유 필수
    public OrderDetailResponse adminCancel(String orderNo, CancelOrderRequest request, Long adminUserId) {
        if (isBlank(request.reason())) {
            throw new IllegalArgumentException("관리자 취소는 사유를 꼭 적어야 합니다.");
        }
        Orders order = findOrder(orderNo);
        OrderStatus status = order.getStatus();

        if (status == OrderStatus.PENDING_PAYMENT) {
            if (!orderStatusHistoryService.cancelPendingOrder(order.getId(), OrderStatusActorType.ADMIN, adminUserId, request.reason())) {
                throw new IllegalStateException("결제 진행 중이거나 주문 상태가 변경되었습니다.");
            }
        } else if (status == OrderStatus.RECEIVED || status == OrderStatus.CONFIRMED || status == OrderStatus.READY) {
            refundService.refundOrder(order, RefundReason.ADMIN_CANCEL, request.reason(), adminUserId);
        } else {
            throw new IllegalStateException("지금 상태(" + status.getDescription() + ")에서는 취소할 수 없습니다. 서울 출발 전까지만 취소할 수 있어요.");
        }
        return getOrderForAdmin(orderNo);
    }

    // 미달 회차 일괄 환불
    // TODO(병합): 미달 처리 방식(이월/전액 환불)이 팀에서 정해지면 확정. A의 미달 판정에서 호출하도록 연결
    public RoundRefundResponse refundRound(Long roundId) {
        List<Orders> targets = orderRepository.findByDeliveryRoundIdAndStatusIn(roundId,
                List.of(OrderStatus.PENDING_PAYMENT, OrderStatus.RECEIVED, OrderStatus.CONFIRMED));

        int successCount = 0;
        List<String> failedOrderNos = new ArrayList<>();
        for (Orders order : targets) {
            // 한 건이 실패해도 나머지는 계속 처리
            try {
                if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
                    if (!orderStatusHistoryService.cancelPendingOrder(order.getId(), OrderStatusActorType.SYSTEM, null, "회차 미달")) {
                        throw new IllegalStateException("결제 진행 중이거나 주문 상태가 변경되었습니다.");
                    }
                } else {
                    refundService.refundOrder(order, RefundReason.ROUND_FAILED, "회차 미달");
                }
                successCount++;
            } catch (RuntimeException e) {
                failedOrderNos.add(order.getOrderNo());
            }
        }
        return new RoundRefundResponse(roundId, targets.size(), successCount, failedOrderNos);
    }

    // ==================== 자동 정리 ====================

    // 오래된 결제대기 주문 만료. PendingOrderExpireScheduler가 주기적으로 부름
    // 결제창을 열었다가 그냥 떠난 주문이 결제대기로 계속 남지 않게 "결제 시간 초과"로 취소함
    // 결제 중(APPROVING)인 주문은 결과를 아직 모르니까 건드리지 않음 (PaymentRecheckScheduler가 먼저 정리)
    // TODO(병합): A의 회차가 들어오면 "회차 출발 30분 전" 기준도 같이 보기
    // 취소한 건수를 돌려줌
    public int expirePendingOrders(LocalDateTime olderThan) {
        List<Orders> targets = orderRepository.findByStatusAndCreatedAtBefore(OrderStatus.PENDING_PAYMENT, olderThan);
        int expired = 0;
        for (Orders order : targets) {
            // 한 건이 실패해도 나머지는 계속 처리
            try {
                if (isPaying(order)) {
                    continue;
                }
                if (orderStatusHistoryService.cancelPendingOrder(order.getId(), OrderStatusActorType.SYSTEM, null, "결제 시간 초과")) {
                    expired++;
                }
            } catch (RuntimeException e) {
                // 다음 주기에 다시 시도
            }
        }
        return expired;
    }

    // ==================== 다른 파트용 ====================

    // 회차별 수량·금액 합계 (A의 달성률 계산용). 결제가 끝난 주문만 셈
    @Transactional(readOnly = true)
    public RoundOrderSum sumByRound(Long roundId) {
        return orderItemRepository.sumByRound(roundId, PAID_STATUSES);
    }

    // ==================== 내부 ====================

    // 이 회원의 옛 결제대기 주문 정리 (주문 생성 때 부름)
    private void cancelOldPendingOrders(Long userId) {
        List<Orders> oldOrders = orderRepository.findByUserIdAndStatus(userId, OrderStatus.PENDING_PAYMENT);
        for (Orders old : oldOrders) {
            if (isPaying(old)) {
                continue; // 승인 결과를 기다리는 중 → 돈이 나갔을 수도 있어서 건드리지 않음
            }
            orderStatusHistoryService.cancelPendingOrder(old.getId(), OrderStatusActorType.SYSTEM, null, "새 주문으로 대체");
        }
    }

    // 승인 결과를 기다리는 결제(APPROVING)가 있는 주문인지
    private boolean isPaying(Orders order) {
        return paymentRepository.existsByOrderAndStatus(order, PaymentStatus.APPROVING);
    }

    private Orders findOrder(String orderNo) {
        return orderRepository.findByOrderNo(orderNo).orElseThrow(
                () -> new IllegalArgumentException("주문을 찾을 수 없습니다. orderNo=" + orderNo)
        );
    }

    // 주문 찾기 + 내 주문인지 확인. 남의 주문이면 "없는 주문"과 같은 메시지
    private Orders findMyOrder(Long userId, String orderNo) {
        Orders order = findOrder(orderNo);
        if (!order.getUserId().equals(userId)) {
            throw new IllegalArgumentException("주문을 찾을 수 없습니다. orderNo=" + orderNo);
        }
        return order;
    }

    private OrderDetailResponse toDetail(Orders order) {
        List<OrderItemResponse> items = new ArrayList<>();
        for (OrderItem item : orderItemRepository.findByOrderOrderByIdAsc(order)) {
            items.add(new OrderItemResponse(
                    item.getProductId(),
                    item.getProductName(),
                    item.getProductPrice(),
                    item.getQuantity(),
                    item.getProductPrice() * item.getQuantity()
            ));
        }
        return new OrderDetailResponse(
                order.getOrderNo(),
                order.getStatus().name(),
                order.getStatus().getDescription(),
                order.getDeliveryRoundId(),
                items,
                order.getItemsAmount(),
                order.getFeeRate(),
                order.getTotalAmount() - order.getItemsAmount(),
                order.getTotalAmount(),
                order.getUsedPoint(),
                order.getTotalAmount() - order.getUsedPoint(),
                order.getEarnPoint(),
                order.getCancelReason(),
                order.getCanceledAt(),
                order.getCreatedAt()
        );
    }

    // 주문번호 만들기. 무작위라 겹칠 확률은 아주 낮지만 혹시 겹치면 다시 만듦
    private String generateUniqueOrderNo() {
        for (int i = 0; i < 5; i++) {
            String orderNo = OrderNoGenerator.generate();
            if (!orderRepository.existsByOrderNo(orderNo)) {
                return orderNo;
            }
        }
        throw new IllegalStateException("주문번호를 만들지 못했습니다. 다시 시도해 주세요.");
    }

    // 토스 결제창에 보여줄 주문명: "소금빵" 또는 "소금빵 외 2건"
    private String makeOrderName(List<OrderItem> items) {
        String first = items.get(0).getProductName();
        if (items.size() == 1) {
            return first;
        }
        return first + " 외 " + (items.size() - 1) + "건";
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
