package com.project.bbang.entity.partD;

import com.project.bbang.entity.partC.Orders;
import com.project.bbang.enums.OrderStatus;
import com.project.bbang.enums.OrderStatusActorType;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "order_status_history",
        indexes = {
                @Index(
                        name = "idx_order_status_history_order_time",
                        columnList = "order_id, changed_at, id"
                )
        }
)
public class OrderStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(nullable = false, name = "order_id")
    private Orders order;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "previous_status",length = 30)
    private OrderStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false,length = 30,name = "next_status")
    private OrderStatus nextStatus;

    @Column(nullable = false, name = "changed_at")
    private LocalDateTime changedAt;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false,length = 20,name = "actor_type")
    private OrderStatusActorType actorType;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(length = 255)
    private String reason;

    protected OrderStatusHistory() { }

    public OrderStatusHistory(Orders order, OrderStatus previousStatus, OrderStatus nextStatus, LocalDateTime changedAt, OrderStatusActorType actorType, Long actorUserId, String reason) {
        this.order = order;
        this.previousStatus = previousStatus;
        this.nextStatus = nextStatus;
        this.changedAt = changedAt;
        this.actorType = actorType;
        this.actorUserId = actorUserId;
        this.reason = reason;
    }

    public Long getId() { return id; }
    public Orders getOrder() { return order; }
    public OrderStatus getPreviousStatus() { return previousStatus; }
    public OrderStatus getNextStatus() { return nextStatus; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public OrderStatusActorType getActorType() { return actorType; }
    public Long getActorUserId() { return actorUserId; }
    public String getReason() { return reason; }
}
