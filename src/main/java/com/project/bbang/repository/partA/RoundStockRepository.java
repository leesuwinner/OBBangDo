package com.project.bbang.repository.partA;

import com.project.bbang.entity.partA.RoundStock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoundStockRepository extends JpaRepository<RoundStock, Long> {

    List<RoundStock> findBySaleRoundId(Long saleRoundId);
}
