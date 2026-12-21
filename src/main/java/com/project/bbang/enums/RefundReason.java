package com.project.bbang.enums;

public enum RefundReason {
    ROUND_FAILED("회차 미달"),
    USER_CANCEL("고객 취소"),
    ADMIN_CANCEL("관리자 취소");

    private final String description;

    RefundReason(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
