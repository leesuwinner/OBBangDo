package com.project.bbang.entity.partD;

import com.project.bbang.entity.partC.Orders;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "pickup_token")
public class PickupToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Orders order;

    @Column(nullable = false, unique = true, length = 36)
    private String token;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = true)
    private LocalDateTime usedAt;

    protected PickupToken() { }

    public PickupToken(Orders order, String token, LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.order = order;
        this.token = token;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public boolean isUsed(){
        return usedAt != null;
    }

    public boolean isExpired(LocalDateTime now){
        // 만료 여부 판단
        return !now.isBefore(expiresAt);
    }

    public void markUsed(LocalDateTime now){
        this.usedAt=now;
    }

    public Long getId() { return id; }
    public Orders getOrder() { return order; }
    public String getToken() { return token; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public LocalDateTime getUsedAt() { return usedAt; }
}
