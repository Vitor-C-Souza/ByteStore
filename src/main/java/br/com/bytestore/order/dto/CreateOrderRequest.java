package br.com.bytestore.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateOrderRequest(
        @NotEmpty(message = "O pedido deve possuir ao menos um item.")
        @Size(max = 50, message = "O pedido pode possuir no máximo 50 itens.")
        List<@Valid OrderItemRequest> items
) {

    public CreateOrderRequest {
        if (items != null) {
            items = List.copyOf(items);
        }
    }
}
