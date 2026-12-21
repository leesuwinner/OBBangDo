package com.project.bbang.enums;

public enum RefundStatus {
    REQUESTED("환불 요청"),
    PG_CANCELED("돈 환불 완료, 포인트 회수 대기"),
    COMPLETED("포인트 회수까지 완료"),
    PG_FAILED("환불 실패");

    private final String description;

    RefundStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
