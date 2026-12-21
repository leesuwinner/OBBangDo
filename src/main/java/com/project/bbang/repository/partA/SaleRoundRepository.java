package com.project.bbang.repository.partA;

import com.project.bbang.entity.partA.SaleRound;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface SaleRoundRepository extends JpaRepository<SaleRound, Long> {

    // 마감 시각이 지났는데 아직 OPEN인 회차 찾기 (스케줄러용)
    List<SaleRound> findByStatusAndDeadlineAtBefore(String status, LocalDateTime now);
}
