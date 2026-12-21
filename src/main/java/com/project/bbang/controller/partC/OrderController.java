package com.project.bbang.controller.partC;

import com.project.bbang.dto.partC.order.CancelOrderRequest;
import com.project.bbang.dto.partC.order.CreateOrderRequest;
import com.project.bbang.dto.partC.order.CreateOrderResponse;
import com.project.bbang.dto.partC.order.OrderDetailResponse;
import com.project.bbang.dto.partC.order.OrderSummaryResponse;
import com.project.bbang.dto.partC.payment.PaymentResponse;
import com.project.bbang.service.partC.OrderService;
import com.project.bbang.service.partC.PaymentService;
import com.project.bbang.util.LoginUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final LoginUserProvider loginUserProvider;

    public OrderController(OrderService orderService, PaymentService paymentService, LoginUserProvider loginUserProvider) {
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.loginUserProvider = loginUserProvider;
    }

    // 주문 생성 (상태 PENDING_PAYMENT). 응답 값으로 프론트가 토스 결제창을 띄움
    // @ResponseStatus(CREATED): 새로 만들었다는 뜻으로 200 대신 201을 돌려줌
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateOrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        Long userId = loginUserProvider.getUserId();
        return orderService.createOrder(userId, request);
    }

    // [B] 내 주문 목록 (주문조회 화면·회원정보 최근 주문)
    @GetMapping
    public List<OrderSummaryResponse> getMyOrders() {
        Long userId = loginUserProvider.getUserId();
        return orderService.getMyOrders(userId);
    }

    // 내 주문 상세
    @GetMapping("/{orderNo}")
    public OrderDetailResponse getOrder(@PathVariable String orderNo) {
        Long userId = loginUserProvider.getUserId();
        return orderService.getOrder(userId, orderNo);
    }

    // 고객 직접 취소 (D의 주문조회 화면 취소 버튼이 호출)
    @PostMapping("/{orderNo}/cancel")
    public OrderDetailResponse cancelOrder(@PathVariable String orderNo, @Valid @RequestBody CancelOrderRequest request) {
        Long userId = loginUserProvider.getUserId();
        return orderService.cancelOrder(userId, orderNo, request);
    }

    // 내 주문의 결제·환불 내역 (D의 주문조회 화면에서 사용)
    @GetMapping("/{orderNo}/payment")
    public List<PaymentResponse> getPayments(@PathVariable String orderNo) {
        Long userId = loginUserProvider.getUserId();
        return paymentService.getPayments(userId, orderNo);
    }
}
