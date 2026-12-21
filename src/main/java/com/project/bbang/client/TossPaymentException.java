package com.project.bbang.client;

// 토스 API 호출이 실패했을 때
// code: 토스가 보낸 에러 코드. 응답을 아예 못 받았으면(네트워크 문제) NETWORK_ERROR
public class TossPaymentException extends RuntimeException {
    public static final String NETWORK_ERROR = "NETWORK_ERROR";

    private final String code;

    public TossPaymentException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    // 응답을 못 받은 경우: 토스 쪽에서 승인이 됐는지 안 됐는지 모름
    public boolean isUnknownResult() {
        return NETWORK_ERROR.equals(code);
    }
}
