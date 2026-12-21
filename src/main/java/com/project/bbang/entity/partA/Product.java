package com.project.bbang.entity.partA;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "bakery_id", nullable = false)
    private Bakery bakery;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int price;

    @Column(length = 500)
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "is_sold_out", nullable = false)
    private boolean soldOut;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    protected Product() {}

    public Product(Bakery bakery, Category category, String name, int price,
                   String description, String imageUrl) {
        this.bakery = bakery;
        this.category = category;
        this.name = name;
        this.price = price;
        this.description = description;
        this.imageUrl = imageUrl;
        this.soldOut = false;
        this.active = true;
    }

    public Long getId() { return id; }
    public Bakery getBakery() { return bakery; }
    public Category getCategory() { return category; }
    public String getName() { return name; }
    public int getPrice() { return price; }
    public String getDescription() { return description; }
    public String getImageUrl() { return imageUrl; }
    public boolean isSoldOut() { return soldOut; }
    public boolean isActive() { return active; }

    public void update(String name, int price, String description, String imageUrl) {
        this.name = name;
        this.price = price;
        this.description = description;
        this.imageUrl = imageUrl;
    }

    // 관리자 "품절 처리 / 품절 해제"
    public void changeSoldOut(boolean soldOut) {
        this.soldOut = soldOut;
    }

    // ---- C파트(주문·장바구니) 호환용 getter ----
    // C의 임시 Product는 isIs_sold_out(), isIs_active()를 썼어요. C 코드를 고치지 않고도 컴파일되게 남겨 둬요.
    // JSON에는 나가지 않게 @JsonIgnore를 붙였어요.
    @JsonIgnore
    public boolean isIs_sold_out() { return soldOut; }

    @JsonIgnore
    public boolean isIs_active() { return active; }
}
