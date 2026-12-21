package com.project.bbang.entity.partC;

/*
    payment {
        BIGINT id PK "결제 ID"
        BIGINT order_id FK "주문 ID"
        VARCHAR pg_payment_key UK "결제 키(발급 전·0원 결제는 NULL)"
        VARCHAR method "결제 수단(전액 포인트는 POINT)"
        INT amount "실결제액 = total_amount - used_point : 이미 계산된 채로 payment로 넘어온다"
        %% [결제 상태] 결제 시도 한 번마다 한 줄
        %% APPROVING: 승인 중. 승인 API를 부르기 직전에 남기는 기록 (서버가 죽어도 찾을 수 있게)
        %% PAID: 결제 완료. 승인 API가 성공함, 주문은 RECEIVED로
        %% FAILED: 결제 실패. 승인 실패, 금액 불일치, 결제창 이탈 등, 주문은 PENDING_PAYMENT 그대로
        %% CANCELED: 결제 취소. 환불이 끝남, 주문은 CANCELED로
        ENUM status "결제 상태: APPROVING / PAID / FAILED / CANCELED"
        DATETIME approved_at "승인일(NULL 허용)"
        DATETIME created_at "생성일"
    }


 */

import com.project.bbang.enums.PaymentStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "payment")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; //결제ID

    @ManyToOne(fetch = FetchType.LAZY)
    // OneToOne이 아닌 ManyToOne인 이유: 실패할 경우에도 동일한 order_id를 통해 재결제 시도해야되어서 튜플 쌓임
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Orders order;

    @Column(unique = true, updatable = false, length = 200)
    private String pgPaymentKey;

    @Column(length = 20)
    // 결제 수단이 enum이 아닌 이유: 토스에서 보내주는 정보이기때문에 원형 그대로 저장.
    // 그리고 method는 PAID 상태일때 초기화됨.
    private String method;

    @Column(nullable = false, updatable = false)
    private int amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    private LocalDateTime approvedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Payment() {}

    public Payment(Orders order, String pgPaymentKey, int amount, PaymentStatus status) {
        this.order = order;
        this.pgPaymentKey = pgPaymentKey;
        this.amount = amount;
        this.status = status;
    }
    public Long getId() { return id; }
    public Orders getOrder() { return order; }
    public String getPgPaymentKey() { return pgPaymentKey; }
    public String getMethod() { return method; }
    public int getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @PrePersist
    void create() {
        createdAt = LocalDateTime.now();
    }

    public void markPaid(String method, LocalDateTime approvedAt) {
        this.status = PaymentStatus.PAID;
        this.method = method;
        this.approvedAt = approvedAt;
        // approvedAt은 토스에서 실제 승인 시각이 오기때문에 LocalDateTime.now()보단 토스에서 값 받아서 초기화
    }
    public void markFailed() { this.status = PaymentStatus.FAILED; }
    public void markCanceled() { this.status = PaymentStatus.CANCELED; }
}
