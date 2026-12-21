package com.project.bbang.repository.partA;


import com.project.bbang.entity.partA.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
