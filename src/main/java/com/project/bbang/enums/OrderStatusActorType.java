package com.project.bbang.enums;

public enum OrderStatusActorType {
    USER, // 고객 - 기능: 주문 취소
    ADMIN, // 관리자 - 기능: 상태변경, 일괄변경, QR수령
    SYSTEM // 시스템 - 기능: 미수령 자동 처리
}
