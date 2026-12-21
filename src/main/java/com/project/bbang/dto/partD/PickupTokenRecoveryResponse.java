package com.project.bbang.dto.partD;

import com.project.bbang.enums.OrderStatus;

import java.time.LocalDateTime;

public record PickupTokenRecoveryResponse(

        String orderNumber, // 토큰과 연결된 주문번호
        OrderStatus orderStatus, // 현재 주문 상태
        boolean tokenUsed, // 해당 QR 토큰 사용 여부
        LocalDateTime tokenUsedAt, // QR 토큰 사용 시간
        long pickupHistoryCount, // 수령 완료 이력 건수
        RecoveryStatus recoveryStatus // 수령 결과 확인 상태

) {

    public enum RecoveryStatus {

        CONFIRMED_PICKED_UP,

        UNRESOLVED

    }
}