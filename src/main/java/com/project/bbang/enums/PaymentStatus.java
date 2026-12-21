package com.project.bbang.enums;

public enum PaymentStatus {
    APPROVING("승인 중"),
    PAID("결제 완료"),
    FAILED("결제 실패"),
    CANCELED("결제 취소");

    private final String description;

    PaymentStatus(String description) { this.description = description; }

    public String getDescription() {
        return description;
    }
}
