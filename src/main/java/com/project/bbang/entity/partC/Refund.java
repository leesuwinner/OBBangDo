package com.project.bbang.entity.partC;

/*

    refund {
        BIGINT id PK "환불 ID"
        BIGINT payment_id FK, UK "결제 ID(결제당 환불 최대 1건)"
        INT amount "환불 금액"
        INT restored_point "돌려준 사용 포인트"
        %% ROUND_FAILED: 회차 미달. 마감 때 기준을 못 채운 회차의 주문
        %% USER_CANCEL: 고객 취소. 회차 마감 전에 고객이 직접 취소
        %% ADMIN_CANCEL: 관리자 취소. 서울 출발 전에 관리자가 사유를 남기고 취소
        ENUM reason "사유: ROUND_FAILED / USER_CANCEL / ADMIN_CANCEL"
        %% [환불 상태] 단계마다 커밋해서 중간에 멈춰도 이어서 처리
        %% REQUESTED: 환불 요청. 취소 API를 부르기 전에 남기는 기록
        %% PG_CANCELED: 돈 환불 완료. 취소 API 성공, 포인트 회수 대기
        %% COMPLETED: 전부 완료. 포인트 회수까지 끝남
        %% PG_FAILED: 환불 실패. 취소 API 실패, 포인트는 건드리지 않고 관리자가 처리
        ENUM status "환불 상태: REQUESTED / PG_CANCELED / COMPLETED / PG_FAILED"
        DATETIME created_at "환불 요청일"
        DATETIME updated_at "수정일"
    }

 */

import com.project.bbang.enums.RefundReason;
import com.project.bbang.enums.RefundStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "refund")
public class Refund {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false, unique = true, updatable = false)
    private Payment payment;

    @Column(nullable = false, updatable = false)
    private int amount;

    @Column(nullable = false, updatable = false)
    private int restoredPoint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private RefundReason reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RefundStatus status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    protected Refund() {}

    public Refund(Payment payment, int amount, int restoredPoint, RefundReason reason) {
        this.payment = payment;
        this.amount = amount;
        this.restoredPoint = restoredPoint;
        this.reason = reason;
        this.status = RefundStatus.REQUESTED;
    }

    @PrePersist
    void create() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void update() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Payment getPayment() { return payment; }
    public int getAmount() { return amount; }
    public int getRestoredPoint() { return restoredPoint; }
    public RefundReason getReason() { return reason; }
    public RefundStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void markPgCanceled() { this.status = RefundStatus.PG_CANCELED; }
    public void markCompleted()  { this.status = RefundStatus.COMPLETED; }
    public void markPgFailed()   { this.status = RefundStatus.PG_FAILED; }
}
