package com.project.bbang.entity.partD;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "delivery_rounds")
public class DeliveryRound {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate departureDate;

    @Column(nullable = false)
    private LocalTime departureTime;

    @Column(nullable = true)
    private LocalDateTime pickupDeadline; // 수령 마감

    protected DeliveryRound() { }

    public DeliveryRound(LocalDate departureDate, LocalTime departureTime, LocalDateTime pickupDeadline) {
        this.departureDate = departureDate;
        this.departureTime = departureTime;
        this.pickupDeadline = pickupDeadline;
    }

    public boolean isPickupDeadlineReached(LocalDateTime now){
        return pickupDeadline != null && !now.isBefore(pickupDeadline);
    }

    public Long getId() { return id; }
    public LocalDate getDepartureDate() { return departureDate; }
    public LocalTime getDepartureTime() { return departureTime; }
    public LocalDateTime getPickupDeadline() { return pickupDeadline; }
}
