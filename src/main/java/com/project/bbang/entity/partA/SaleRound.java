package com.project.bbang.entity.partA;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
// 이름을 SaleRound로 바꾼 이유: D파트에 같은 이름의 DeliveryRound(배송 회차)가 이미 있어서 충돌해요.
@Table(name = "sale_round")
public class SaleRound {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "bakery_id", nullable = false)
    private Bakery bakery;

    @Column(name = "delivery_date", nullable = false)
    private LocalDate deliveryDate;

    @Column(name = "round_no", nullable = false)
    private int roundNo;

    @Column(name = "deadline_at", nullable = false)
    private LocalDateTime deadlineAt;

    @Column(name = "departure_at", nullable = false)
    private LocalDateTime departureAt;

    @Column(name = "departed_at")
    private LocalDateTime departedAt;

    @Column(name = "arrival_at", nullable = false)
    private LocalDateTime arrivalAt;

    @Column(name = "expected_arrival_at")
    private LocalDateTime expectedArrivalAt;

    @Column(name = "arrived_at")
    private LocalDateTime arrivedAt;

    @Column(name = "min_quantity", nullable = false)
    private int minQuantity;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    protected SaleRound() {}

    public SaleRound(Bakery bakery, LocalDate deliveryDate, int roundNo,
                         LocalDateTime deadlineAt, LocalDateTime departureAt,
                         LocalDateTime arrivalAt, int minQuantity) {
        this.bakery = bakery;
        this.deliveryDate = deliveryDate;
        this.roundNo = roundNo;
        this.deadlineAt = deadlineAt;
        this.departureAt = departureAt;
        this.arrivalAt = arrivalAt;
        this.minQuantity = minQuantity;
        this.status = "OPEN";
    }

    public Long getId() { return id; }
    public Bakery getBakery() { return bakery; }
    public LocalDate getDeliveryDate() { return deliveryDate; }
    public int getRoundNo() { return roundNo; }
    public LocalDateTime getDeadlineAt() { return deadlineAt; }
    public LocalDateTime getDepartureAt() { return departureAt; }
    public LocalDateTime getDepartedAt() { return departedAt; }
    public LocalDateTime getArrivalAt() { return arrivalAt; }
    public LocalDateTime getExpectedArrivalAt() { return expectedArrivalAt; }
    public LocalDateTime getArrivedAt() { return arrivedAt; }
    public int getMinQuantity() { return minQuantity; }
    public String getStatus() { return status; }
    public LocalDateTime getConfirmedAt() { return confirmedAt; }

    public void confirm() {
        this.status = "CONFIRMED";
        this.confirmedAt = LocalDateTime.now();
    }

    public void fail() {
        this.status = "FAILED";
    }

}