package com.project.bbang.controller.partD;

import com.project.bbang.dto.partD.OrderResponse;
import com.project.bbang.dto.partD.OrderStatusHistoryResponse;
import com.project.bbang.dto.partD.OrderStatusUpdateRequest;
import com.project.bbang.service.partD.ShippingOrderService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@AllArgsConstructor
public class ShippingOrderController {
    private final ShippingOrderService orderService;

    /* 주문 조회 */
    @GetMapping("/{orderNumber}/shipping")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String orderNumber,
                                                  HttpSession session) {
        // 세션에서 loginUserId 가져오기
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        // 기존 Service 호출
        return ResponseEntity.ok(orderService.getOrder(orderNumber, loginUserId));
    }

    /* 관리자 주문 상태 변경 */
    @PatchMapping("/{orderNumber}/status")
    public ResponseEntity<OrderResponse> updateStatus(@PathVariable String orderNumber,
                                                      @Valid @RequestBody OrderStatusUpdateRequest request,
                                                      HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        return ResponseEntity.ok(orderService.updateStatus(orderNumber, request.nextStatus(), loginUserId));
    }

    /* 주문 상태 변경 이력 조회 */
    @GetMapping("/{orderNumber}/history")
    public ResponseEntity<List<OrderStatusHistoryResponse>> getOrderHistory(@PathVariable String orderNumber,
                                                                            HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        return ResponseEntity.ok(orderService.getOrderHistory(orderNumber, loginUserId));
    }
}
