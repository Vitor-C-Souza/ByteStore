package br.com.bytestore.order.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrderDtoTest {

    @Test
    void createOrderRequestShouldDefensivelyCopyItems() {
        List<OrderItemRequest> items = new ArrayList<>();
        items.add(new OrderItemRequest(UUID.randomUUID(), 2));

        CreateOrderRequest request = new CreateOrderRequest(items);
        items.clear();

        assertEquals(1, request.items().size());
        List<OrderItemRequest> immutableItems = request.items();
        assertThrows(UnsupportedOperationException.class, immutableItems::clear);
    }

    @Test
    void orderResponseShouldDefensivelyCopyItems() {
        List<OrderItemResponse> items = new ArrayList<>();
        items.add(new OrderItemResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-001",
                "Mouse",
                1,
                BigDecimal.valueOf(50),
                BigDecimal.valueOf(50)
        ));

        OrderResponse response = new OrderResponse(
                UUID.randomUUID(),
                BigDecimal.valueOf(50),
                LocalDateTime.now(),
                items
        );
        items.clear();

        assertEquals(1, response.items().size());
        List<OrderItemResponse> immutableItems = response.items();
        assertThrows(UnsupportedOperationException.class, immutableItems::clear);
    }
}
