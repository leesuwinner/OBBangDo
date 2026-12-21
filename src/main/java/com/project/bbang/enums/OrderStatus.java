package com.project.bbang.enums;

public enum OrderStatus {
    PENDING_PAYMENT("결제대기"),
    RECEIVED("주문접수"),
    CONFIRMED("회차 확정"),
    READY("빵집 준비완료"),
    DEPARTED("서울 출발"),
    WAITING_PICKUP("픽업 대기"),
    PICKED_UP("수령완료"),
    CANCELED("취소"),
    NOT_PICKED_UP("미수령");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
