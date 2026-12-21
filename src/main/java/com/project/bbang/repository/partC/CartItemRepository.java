package com.project.bbang.repository.partC;

import com.project.bbang.entity.partC.Cart;
import com.project.bbang.entity.partC.CartItem;
import com.project.bbang.entity.partA.Product;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    // 장바구니 상품 목록. 상품명·가격이 꼭 필요해서 product를 JOIN으로 한 번에 가져옴(N+1 방지)
    // OrderByIdAsc: 담은 순서대로 보여주려고 (ORDER BY가 없으면 새로고침할 때 순서가 바뀔 수 있음)
    @EntityGraph(attributePaths = "product")
    List<CartItem> findByCartOrderByIdAsc(Cart cart);

    // 같은 상품이 이미 담겨 있는지 확인 (담기에서 수량 합치기용)
    Optional<CartItem> findByCartAndProduct(Cart cart, Product product);

    // 결제 완료 후 장바구니 비우기
    void deleteByCart(Cart cart);
}
