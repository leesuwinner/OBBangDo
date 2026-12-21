package com.project.bbang.controller.partD;

import com.project.bbang.dto.partD.OrderStatusUpdateRequest;
import com.project.bbang.dto.partD.RoundStatusUpdateResponse;
import com.project.bbang.service.partD.ShippingOrderService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/delivery-rounds")
@AllArgsConstructor
public class DeliveryRoundController {
    private final ShippingOrderService orderService;

    /* 개별 상태 변경 */
    @PatchMapping("/{deliveryRoundId}/status")
    public ResponseEntity<RoundStatusUpdateResponse> updateRoundStatus(@PathVariable Long deliveryRoundId,
                                                                       @Valid @RequestBody OrderStatusUpdateRequest request,
                                                                       HttpSession session) {
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        // 1. 변경 건수 저장
        int updatedCount = orderService.updateRoundStatus(
                deliveryRoundId, request.nextStatus(), loginUserId);

        // 2. 응답 DTO 생성
        RoundStatusUpdateResponse response = new RoundStatusUpdateResponse(
                deliveryRoundId, request.nextStatus(), updatedCount
        );

        // 3. 응답 반환
        return ResponseEntity.ok(response);

    }
}
