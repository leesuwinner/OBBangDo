package com.project.bbang.entity.partA;

import jakarta.persistence.*;

@Entity
@Table(name = "round_stock")
public class RoundStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "sale_round_id", nullable = false)
    private SaleRound saleRound;

    @ManyToOne
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "max_qty", nullable = false)
    private int maxQty;

    @Column(name = "ordered_qty", nullable = false)
    private int orderedQty;

    protected RoundStock() {}

    public RoundStock(SaleRound saleRound, Product product, int maxQty) {
        this.saleRound = saleRound;
        this.product = product;
        this.maxQty = maxQty;
        this.orderedQty = 0;
    }

    public Long getId() { return id; }
    public SaleRound getSaleRound() { return saleRound; }
    public Product getProduct() { return product; }
    public int getMaxQty() { return maxQty; }
    public int getOrderedQty() { return orderedQty; }
}