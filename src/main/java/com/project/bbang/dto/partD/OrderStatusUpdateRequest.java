package com.project.bbang.dto.partD;


import com.project.bbang.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusUpdateRequest(@NotNull OrderStatus nextStatus) {
}
