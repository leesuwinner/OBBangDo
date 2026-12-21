package com.project.bbang.dto.partD;

import java.util.List;
import java.util.stream.Collectors;

import com.project.bbang.entity.partC.OrderItem;
import com.project.bbang.entity.partC.Orders;
import com.project.bbang.enums.OrderStatus;

public record OrderResponse(
        Long id,
        String orderNumber,
        String productName,
        int quantity,
        int totalPrice,
        OrderStatus status
) {
    public static OrderResponse from(Orders order, List<OrderItem> items){
        return new OrderResponse(
                order.getId(),
                order.getOrderNo(),
                items.isEmpty() ? "상품 정보 없음" : items.size() == 1
                        ? items.get(0).getProductName()
                        : items.stream()
                            .map(item -> item.getProductName() + " (" + item.getQuantity() + "개)")
                            .collect(Collectors.joining(", ")),
                items.stream().mapToInt(OrderItem::getQuantity).sum(),
                order.getTotalAmount(),
                order.getStatus()
        );
    }

}
