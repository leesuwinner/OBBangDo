package com.Portfolio.OBBangDo.repository;

import com.Portfolio.OBBangDo.entity.PointHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PointHistoryRepository extends JpaRepository<PointHistory, Long> {
    List<PointHistory> findByUserIdOrderByIdDesc(Long userId);   // 최신 내역이 위로

    Optional<PointHistory> findByOrderIdAndType(Long orderId, String type);   // 주문별 EARN / USE 찾기
}