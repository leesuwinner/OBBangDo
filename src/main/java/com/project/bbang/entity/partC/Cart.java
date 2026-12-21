package com.project.bbang.entity.partC;

import com.Portfolio.OBBangDo.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/*
    cart {
        BIGINT id PK "장바구니 ID"
        BIGINT user_id FK, UK "회원 ID"
        DATETIME created_at "생성일"
    }

 */

@Entity
@Table(name = "cart")
public class Cart {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true, updatable = false)
    private User user;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Cart() {}

    public Cart(User user) {
        this.user = user;
    }

    @PrePersist
    void created() {
        createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
