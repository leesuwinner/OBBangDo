package com.project.bbang.controller.partC;

import com.project.bbang.util.LoginUserProvider;

import com.project.bbang.dto.partC.PageResponse;
import com.project.bbang.dto.partC.order.CancelOrderRequest;
import com.project.bbang.dto.partC.order.OrderDetailResponse;
import com.project.bbang.dto.partC.order.OrderSummaryResponse;
import com.project.bbang.dto.partC.order.RoundRefundResponse;
import com.project.bbang.dto.partC.payment.PaymentResponse;
import com.project.bbang.enums.OrderStatus;
import com.project.bbang.service.partC.OrderService;
import com.project.bbang.service.partC.PaymentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

// 관리자 주문·결제 API
// C+D 임시 세션 관리자 검증 사용. B 통합 시 실제 인증 연동.
@RestController
@RequestMapping("/api/admin")
public class AdminOrderController {
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final LoginUserProvider loginUserProvider;

    public AdminOrderController(OrderService orderService, PaymentService paymentService, LoginUserProvider loginUserProvider) {
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.loginUserProvider = loginUserProvider;
    }

    // 주문 목록·검색. 예: /api/admin/orders?status=RECEIVED&roundId=3&from=2026-12-01&to=2026-12-09&page=0&size=20
    // @RequestParam(required = false): 안 보내도 됨 → 그 조건은 검색에서 빠짐
    @GetMapping("/orders")
    public PageResponse<OrderSummaryResponse> searchOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) Long roundId,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        loginUserProvider.getAdminUserId();
        return orderService.searchOrders(status, roundId, orderNo, from, to, page, size);
    }

    // 주문 상세 (결제·환불은 /api/admin/payments 또는 상세 화면에서 결제 내역 API를 같이 사용)
    @GetMapping("/orders/{orderNo}")
    public OrderDetailResponse getOrder(@PathVariable String orderNo) {
        loginUserProvider.getAdminUserId();
        return orderService.getOrderForAdmin(orderNo);
    }

    // 관리자 취소 (서울 출발 전까지, 사유 필수) 후 전액 환불
    @PostMapping("/orders/{orderNo}/cancel")
    public OrderDetailResponse cancelOrder(@PathVariable String orderNo, @Valid @RequestBody CancelOrderRequest request) {
        Long adminUserId = loginUserProvider.getAdminUserId();
        return orderService.adminCancel(orderNo, request, adminUserId);
    }

    // 미달 회차 일괄 환불
    // TODO(병합): 미달 처리 방식이 "전액 환불"로 정해졌을 때만 사용
    @PostMapping("/rounds/{roundId}/refunds")
    public RoundRefundResponse refundRound(@PathVariable Long roundId) {
        loginUserProvider.getAdminUserId();
        return orderService.refundRound(roundId);
    }

    // 결제 내역 (결제·환불 건)
    @GetMapping("/payments")
    public PageResponse<PaymentResponse> getPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        loginUserProvider.getAdminUserId();
        return paymentService.getAllPayments(page, size);
    }
}
