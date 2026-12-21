package com.project.bbang.repository.partA;

import com.project.bbang.entity.partA.Bakery;
import com.project.bbang.entity.partA.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BakeryRepository extends JpaRepository<Bakery, Long> {
}
