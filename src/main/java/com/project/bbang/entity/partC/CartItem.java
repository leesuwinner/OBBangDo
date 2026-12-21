package com.project.bbang.entity.partC;

import com.project.bbang.entity.partA.Product; // [A 합치기] C 임시 Product 대신 A 상품
import jakarta.persistence.*;

/*
    cart_item {
        BIGINT id PK "장바구니 상품 ID"
        BIGINT cart_id FK "장바구니 ID"
        %% 상품 ID로 상품 테이블에서 상품ID, 상품 이름 들고오기
        BIGINT product_id FK "상품 ID"
        INT quantity "수량"
    }

    quantity는 최소 1. 0일 경우 삭제됨. 삭제 자체는 service에서 행하고 여기까지 quantity=0이 흘러들어오면 비정상이므로 예외처리
 */

@Entity
@Table(name = "cart_item",
        uniqueConstraints = @UniqueConstraint(columnNames = {"cart_id", "product_id"})) // 한 장바구니에 같은 상품은 한 줄만
public class CartItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false, updatable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    protected CartItem() {
    }

    public CartItem(Cart cart, Product product, int quantity) {
        validateQuantity(quantity);
        this.cart = cart;
        this.product = product;
        this.quantity = quantity;
    }

    public void updateQuantity(int quantity) {
        validateQuantity(quantity);
        this.quantity = quantity;
    }

    private void validateQuantity(int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("수량은 1 이상이어야 합니다.");
        }
    }

    public Long getId() {
        return id;
    }

    public Cart getCart() {
        return cart;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }
}