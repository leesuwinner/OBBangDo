package com.project.bbang.entity.partC;

/*
    orders {
        BIGINT id PK "주문 ID"
        VARCHAR order_no UK "주문번호"
        %% 회원 ID는 로그인한 회원의 장바구니(cart.user)에서 복사. 회원 테이블과는 FK 없이 숫자만 보관
        BIGINT user_id "회원 ID"
        %% 회차 ID는 주문 페이지에서 직접 입력해서 넣을 예정
        BIGINT delivery_round_id FK "회차 ID"
        %% [주문 상태] 순서대로 진행, CANCELED와 NOT_PICKED_UP은 중간에 빠지는 예외 상태
        %% PENDING_PAYMENT: 결제대기. 결제 버튼을 눌러 주문이 만들어졌을 때 (C)
        %% RECEIVED: 주문접수. 결제 승인이 성공했을 때 (C)
        %% CONFIRMED: 회차 확정. 마감 때 기준을 채웠거나 최대 수량이 다 찼을 때 (A)
        %% READY: 빵집 준비완료. 빵집이 빵을 다 준비했을 때 (D)
        %% DEPARTED: 서울 출발. 빵이 KTX로 출발했을 때 (D)
        %% WAITING_PICKUP: 픽업 대기. 서울역에 도착해 고객을 기다릴 때 (D)
        %% PICKED_UP: 수령완료. 고객이 QR로 빵을 받아 갔을 때 (D)
        %% CANCELED: 취소. 고객 취소, 관리자 취소, 회차 미달 환불이 끝났을 때 (C)
        %% NOT_PICKED_UP: 미수령. 수령 기한까지 고객이 안 가져갔을 때 (D)
        VARCHAR status "PENDING_PAYMENT / RECEIVED / CONFIRMED / READY / DEPARTED / WAITING_PICKUP / PICKED_UP / CANCELED / NOT_PICKED_UP"
        INT items_amount "빵 값 합계"
        %% 수수료율은 기본 12%, 5만원+: 9%, 10만원+: 6%
        INT fee_rate "수수료율(%)"
        %% 빵 값 합계(items_amount) + 수수료(포인트 차감 전)
        INT total_amount "총 결제 금액"
        %% used_point의 default는 0
        INT used_point "사용 포인트(0부터 전액까지)"
        %% earn_point의 default는 0
        INT earn_point "적립 예정 포인트"
        %% 취소 사유와 취소일은 status가 CANCELED일 경우 NULL이면 안됨
        VARCHAR cancel_reason "취소 사유(NULL 허용)"
        DATETIME canceled_at "취소일(NULL 허용)"
        DATETIME created_at "주문일"
    }
 */

import com.project.bbang.enums.OrderStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Orders {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 30)
    private String orderNo;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, updatable = false)
    private Long deliveryRoundId; // 나중에 delivery테이블 합치면 외래키로 변환

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, updatable = false)
    private int itemsAmount;

    @Column(nullable = false, updatable = false)
    private int feeRate;

    @Column(nullable = false, updatable = false)
    private int totalAmount;

    @Column(nullable = false, updatable = false)
    private int usedPoint;

    @Column(nullable = false, updatable = false)
    private int earnPoint;

    @Column(length = 200)
    private String cancelReason;

    @Column
    private LocalDateTime canceledAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Orders() {}

    public Orders(
            String orderNo, Long userId, Long deliveryRoundId, int itemsAmount, int feeRate, int totalAmount, int usedPoint, int earnPoint) {
        this.orderNo = orderNo;
        this.userId = userId;
        this.deliveryRoundId = deliveryRoundId;
        this.status = OrderStatus.PENDING_PAYMENT;
        this.itemsAmount = itemsAmount;
        this.feeRate = feeRate;
        this.totalAmount = totalAmount;
        this.usedPoint = usedPoint;
        this.earnPoint = earnPoint;
    }

    @PrePersist
    void created() {
        createdAt = LocalDateTime.now();
    }

    public void changeStatus(OrderStatus status) {
        this.status = status;
    }

    public void recordCancel(String reason) {
        this.status = OrderStatus.CANCELED;
        this.cancelReason = reason;
        this.canceledAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getOrderNo() { return orderNo; }
    public Long getUserId() { return userId; }
    public Long getDeliveryRoundId() { return deliveryRoundId; }
    public OrderStatus getStatus() { return status; }
    public int getItemsAmount() { return itemsAmount; }
    public int getFeeRate() { return feeRate; }
    public int getTotalAmount() { return totalAmount; }
    public int getUsedPoint() { return usedPoint; }
    public int getEarnPoint() { return earnPoint; }
    public String getCancelReason() { return cancelReason; }
    public LocalDateTime getCanceledAt() { return canceledAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}