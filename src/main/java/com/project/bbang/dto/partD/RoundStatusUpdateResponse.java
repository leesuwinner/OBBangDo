package com.project.bbang.dto.partD;

import com.project.bbang.enums.OrderStatus;

public record RoundStatusUpdateResponse(
        Long deliveryRoundId,
        OrderStatus status,
        int updatedCount
) {
}
