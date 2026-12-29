package br.com.bytestore.order.dto;

import br.com.bytestore.order.CustomerOrder;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        BigDecimal total,
        LocalDateTime createdAt,
        List<OrderItemResponse> items
) {

    public OrderResponse {
        items = List.copyOf(items);
    }

    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getTotal(),
                order.getCreatedAt(),
                order.getItems().stream().map(OrderItemResponse::from).toList()
        );
    }
}
