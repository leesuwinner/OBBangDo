package com.Portfolio.OBBangDo.dto;

import com.Portfolio.OBBangDo.entity.PointHistory;

import java.time.LocalDateTime;

public record PointHistoryResponse(Long id, String type, String status, int amount,
                                   Integer balanceAfter, String reason, LocalDateTime createdAt) {
    public static PointHistoryResponse from(PointHistory h) {
        return new PointHistoryResponse(h.getId(), h.getType(), h.getStatus(), h.getAmount(),
                h.getBalanceAfter(), h.getReason(), h.getCreatedAt());
    }

}