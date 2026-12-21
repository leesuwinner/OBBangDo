package com.project.bbang.repository.partC;

import com.project.bbang.entity.partC.Orders;
import com.project.bbang.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Orders, Long> {
    // 주문번호로 찾기 (토스의 orderId = 우리 orderNo)
    Optional<Orders> findByOrderNo(String orderNo);

    // 주문번호 중복 확인 (주문번호 만들 때)
    boolean existsByOrderNo(String orderNo);

    // 회차의 특정 상태 주문들 (미달 회차 일괄 환불용)
    List<Orders> findByDeliveryRoundIdAndStatusIn(Long deliveryRoundId, Collection<OrderStatus> statuses);

    // 회원의 특정 상태 주문들 (새 주문을 만들 때 옛 결제대기 주문 정리용)
    List<Orders> findByUserIdAndStatus(Long userId, OrderStatus status);

    // [B] 내 주문 목록 (주문조회·회원정보 화면). 최신 주문부터
    List<Orders> findByUserIdOrderByIdDesc(Long userId);

    // 특정 상태로 오래 남은 주문들 (오래된 결제대기 주문 만료용)
    List<Orders> findByStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime time);

    // 관리자 주문 검색. 조건을 안 넣으면(null) 그 조건은 무시
    // 메서드 이름으로 만들기엔 조건이 많아서 JPQL을 직접 씀. 엔티티 이름(Orders)과 필드 이름으로 씀
    @Query("SELECT o FROM Orders o " +
            "WHERE (:status IS NULL OR o.status = :status) " +
            "AND (:roundId IS NULL OR o.deliveryRoundId = :roundId) " +
            "AND (:orderNo IS NULL OR o.orderNo = :orderNo) " +
            "AND (:from IS NULL OR o.createdAt >= :from) " +
            "AND (:to IS NULL OR o.createdAt < :to)")
    Page<Orders> search(@Param("status") OrderStatus status,
                        @Param("roundId") Long roundId,
                        @Param("orderNo") String orderNo,
                        @Param("from") LocalDateTime from,
                        @Param("to") LocalDateTime to,
                        Pageable pageable);

    // D: 주문 상태 변경·QR 처리에 사용하는 비관적 락
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Orders o WHERE o.orderNo = :orderNo")
    Optional<Orders> findByOrderNoForUpdate(@Param("orderNo") String orderNo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Orders o WHERE o.id = :orderId")
    Optional<Orders> findByIdForUpdate(@Param("orderId") Long orderId);

    // D: 배송 회차 주문 목록 및 정렬된 락 획득 대상
    List<Orders> findAllByDeliveryRoundIdOrderByIdAsc(Long deliveryRoundId);

    @Query("SELECT o.id FROM Orders o WHERE o.deliveryRoundId = :deliveryRoundId ORDER BY o.id ASC")
    List<Long> findOrderIdsByDeliveryRoundId(@Param("deliveryRoundId") Long deliveryRoundId);

    // D: 미수령 마감 대상. C의 Long deliveryRoundId 모델을 그대로 사용
    @Query("SELECT o.id FROM Orders o WHERE o.status = :status " +
            "AND EXISTS (SELECT r.id FROM DeliveryRound r " +
            "WHERE r.id = o.deliveryRoundId AND r.pickupDeadline <= :now) " +
            "ORDER BY o.id ASC")
    List<Long> findUnpickedOrderIds(@Param("status") OrderStatus status, @Param("now") LocalDateTime now);
}
