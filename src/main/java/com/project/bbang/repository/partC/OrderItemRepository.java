package com.project.bbang.repository.partC;

import com.project.bbang.dto.partC.order.RoundOrderSum;
import com.project.bbang.entity.partC.OrderItem;
import com.project.bbang.entity.partC.Orders;
import com.project.bbang.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    // 주문의 상품 목록. 상품명·가격은 주문 때 복사해 둬서 Product JOIN이 필요 없음
    List<OrderItem> findByOrderOrderByIdAsc(Orders order);

    // 회차별 수량·금액 합계 (A의 달성률용)
    // SELECT new: 조회 결과를 바로 RoundOrderSum 객체로 만들어 줌
    @Query("SELECT new com.project.bbang.dto.partC.order.RoundOrderSum(" +
            "COUNT(DISTINCT o.id), " +
            "COALESCE(SUM(oi.quantity), 0L), " +
            "COALESCE(SUM(oi.productPrice * oi.quantity), 0L)) " +
            "FROM OrderItem oi JOIN oi.order o " +
            "WHERE o.deliveryRoundId = :roundId AND o.status IN :statuses")
    RoundOrderSum sumByRound(@Param("roundId") Long roundId,
                             @Param("statuses") Collection<OrderStatus> statuses);
}
