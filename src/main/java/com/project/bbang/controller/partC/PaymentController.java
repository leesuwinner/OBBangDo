package com.project.bbang.controller.partC;

import com.project.bbang.dto.partC.payment.ConfirmRequest;
import com.project.bbang.dto.partC.payment.ConfirmResponse;
import com.project.bbang.dto.partC.payment.FailRequest;
import com.project.bbang.service.partC.PaymentService;
import com.project.bbang.util.LoginUserProvider;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;
    private final LoginUserProvider loginUserProvider;

    public PaymentController(PaymentService paymentService, LoginUserProvider loginUserProvider) {
        this.paymentService = paymentService;
        this.loginUserProvider = loginUserProvider;
    }

    // 결제 승인. 토스 successUrl 페이지에서 프론트가 호출
    // 실패해도 200 + success:false로 돌려줌 (화면은 message를 보여주면 됨)
    @PostMapping("/confirm")
    public ConfirmResponse confirm(@Valid @RequestBody ConfirmRequest request) {
        Long userId = loginUserProvider.getUserId();
        return paymentService.confirm(userId, request);
    }

    // 결제 실패 기록. 토스 failUrl 페이지에서 프론트가 호출. 응답 body 없음
    @PostMapping("/fail")
    public void fail(@Valid @RequestBody FailRequest request) {
        Long userId = loginUserProvider.getUserId();
        paymentService.fail(userId, request);
    }
}
