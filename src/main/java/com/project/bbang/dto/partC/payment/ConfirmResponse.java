package com.project.bbang.dto.partC.payment;

import java.time.LocalDateTime;

// 결제 승인 결과
// 실패도 예외 대신 이 응답으로 돌려줌: 예외를 던지면 실패 기록(FAILED)까지 롤백될 수 있어서
public record ConfirmResponse(
        boolean success,
        String orderNo,
        int amount,
        String method,          // 성공했을 때만
        LocalDateTime approvedAt, // 성공했을 때만
        String message          // 실패했을 때 화면에 보여줄 문구
) {
    public static ConfirmResponse success(String orderNo, int amount, String method, LocalDateTime approvedAt) {
        return new ConfirmResponse(true, orderNo, amount, method, approvedAt, null);
    }

    public static ConfirmResponse fail(String orderNo, int amount, String message) {
        return new ConfirmResponse(false, orderNo, amount, null, null, message);
    }
}
