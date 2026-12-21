package com.project.bbang.controller.partD;

import com.project.bbang.dto.partD.AdminShippingRoundResponse;
import com.project.bbang.dto.partD.OrderResponse;
import com.project.bbang.service.partD.ShippingOrderService;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/shipping")
@AllArgsConstructor
public class AdminShippingController {
    private final ShippingOrderService orderService;

    @GetMapping("/orders/{orderNumber}")
    public ResponseEntity<OrderResponse> getAdminOrder(@PathVariable String orderNumber,
                                                       HttpSession session){

        // 인증된 사용자 ID 확인
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        // 관리자 권한 검증
        return ResponseEntity.ok(orderService.getAdminOrder(orderNumber, loginUserId));
    }


    /* 관리자 배송 회차 목록 조회 */
    @GetMapping("/rounds")
    public ResponseEntity<List<AdminShippingRoundResponse>>
    getAdminShippingRounds(HttpSession session) {

        // 1. 로그인 사용자 ID 조회
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        // 2. 배송 회차 목록 조회
        List<AdminShippingRoundResponse> responses =
                orderService.getAdminShippingRounds(loginUserId);

        // 3. 응답 반환
        return ResponseEntity.ok(responses);
    }

}
