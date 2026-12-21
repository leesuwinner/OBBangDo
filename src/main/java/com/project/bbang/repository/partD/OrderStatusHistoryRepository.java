package com.project.bbang.repository.partD;

import com.project.bbang.entity.partD.OrderStatusHistory;
import com.project.bbang.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderStatusHistoryRepository
        extends JpaRepository<OrderStatusHistory, Long> {

    List<OrderStatusHistory>
    findByOrder_IdOrderByChangedAtAscIdAsc(Long orderId);

    // 특정 주문의 상태 변경 이력 건수 조회
    long countByOrder_IdAndNextStatus(
            Long orderId,
            OrderStatus nextStatus
    );
}