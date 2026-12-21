package com.Portfolio.OBBangDo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity // 안녕하세요 저는 엔티티 입니다
@Table(name = "point_history")  // 그리고 제 이름은 뽀인트 히스토리에용
public class PointHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // 포인트 내역 ID
    private Long id;

    @Column(name = "user_id", nullable = false)                        // 회원 ID
    private Long userId;

    @Column(name = "order_id", nullable = true)                       // 주문 ID
    private Long orderId;

    @Column(name = "parent_id", nullable = true)                      // 원본 내역
    private Long parentId;

    @Column(nullable = false)                                         //타입 : EARN / USE / RESTORE / ADJUST
    private String type;

    @Column(nullable = false)                                         //상태 : PENDING / CONFIRMED / CANCELED
    private String status;

    @Column(nullable = false)                                         // 적립- 복원+ / 사용- / 조정 +/-
    private int amount;

    @Column(name = "balance_after")                 // 처리 후 잔액
    private Integer balanceAfter;

    @Column                                         // 사유
    private String reason;

    @Column(name = "created_at", nullable = false)                    // 발생일
    private LocalDateTime createdAt;

    @Column(name = "confirmed_at", nullable = true)                    // 확정일
    private LocalDateTime confirmedAt;

    public PointHistory() {} // 기본 생성자

    @PrePersist
    void creat(){
        createdAt = LocalDateTime.now();
    }

    public static PointHistory adjust(Long userId, int amount, int balanceAfter, String reason) {
        PointHistory h = new PointHistory();
        h.userId = userId;
        h.type = "ADJUST";
        h.status = "CONFIRMED";
        h.amount = amount;
        h.balanceAfter = balanceAfter;
        h.reason = reason;
        h.confirmedAt = LocalDateTime.now();
        return h;
    }

    // 결제 시 적립 예정 (잔액은 아직 안 늘어남)
    public static PointHistory earnPending(Long userId, Long orderId, int amount) {
        PointHistory h = new PointHistory();
        h.userId = userId;
        h.orderId = orderId;
        h.type = "EARN";
        h.status = "PENDING";
        h.amount = amount;
        h.reason = "주문 적립 예정";
        return h;
    }

    // 결제 시 포인트 사용 (바로 차감, 금액은 마이너스로 저장)
    public static PointHistory use(Long userId, Long orderId, int amount, int balanceAfter) {
        PointHistory h = new PointHistory();
        h.userId = userId;
        h.orderId = orderId;
        h.type = "USE";
        h.status = "CONFIRMED";
        h.amount = -amount;
        h.balanceAfter = balanceAfter;
        h.reason = "주문 결제 사용";
        h.confirmedAt = LocalDateTime.now();
        return h;
    }

    // 취소 시 사용 포인트 복원 (parentId = 원래 USE 내역)
    public static PointHistory restore(PointHistory used, int balanceAfter) {
        PointHistory h = new PointHistory();
        h.userId = used.userId;
        h.orderId = used.orderId;
        h.parentId = used.id;
        h.type = "RESTORE";
        h.status = "CONFIRMED";
        h.amount = -used.amount;          // USE가 -500이면 +500
        h.balanceAfter = balanceAfter;
        h.reason = "주문 취소 복원";
        h.confirmedAt = LocalDateTime.now();
        return h;
    }

    // 적립 예정 → 확정
    public void confirm(int balanceAfter) {
        this.status = "CONFIRMED";
        this.balanceAfter = balanceAfter;
        this.confirmedAt = LocalDateTime.now();
    }

    // 취소 표시 (적립 예정 취소, 또는 복원된 USE 표시)
    public void cancel() {
        this.status = "CANCELED";
    }



    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getParentId() {
        return parentId;
    }

    public String getType() {
        return type;
    }

    public String getStatus() {
        return status;
    }

    public int getAmount() {
        return amount;
    }

    public Integer getBalanceAfter() {
        return balanceAfter;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }
}
