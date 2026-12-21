package com.project.bbang.entity.partC;

/*
    order_item {
        BIGINT id PK "주문 상품 ID"
        BIGINT order_id FK "주문 ID"
        %% 상품 ID와 수량은 cart_item에서, 상품명과 가격은 상품 테이블에서 가져와 복사
        BIGINT product_id "상품 ID"
        %% 상품명과 단가는 주문 당시 기준으로 저장
        VARCHAR product_name "상품명"
        INT product_price "단가"
        INT quantity "수량"
    }
 */

import jakarta.persistence.*;

@Entity
@Table(name = "order_item")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private Orders order;

    @Column(nullable = false, updatable = false)
    private Long productId;

    @Column(nullable = false, updatable = false, length = 100)
    private String productName;

    @Column(nullable = false, updatable = false)
    private int productPrice;

    @Column(nullable = false, updatable = false)
    private int quantity;

    protected OrderItem() {}

    public OrderItem(Orders order, Long productId, String productName, int productPrice, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("수량은 1 이상이어야 합니다.");
        }
        if (productPrice < 0) {
            throw new IllegalArgumentException("가격은 0 이상이어야 합니다.");
        }
        this.order = order;
        this.productId = productId;
        this.productName = productName;
        this.productPrice = productPrice;
        this.quantity = quantity;
    }

    public Long getId() {
        return id;
    }

    public Orders getOrder() {
        return order;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public int getProductPrice() {
        return productPrice;
    }

    public int getQuantity() {
        return quantity;
    }
}
