package br.com.bytestore.inventory.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record StockAdjustmentRequest(
        @NotNull(message = "A quantidade de ajuste é obrigatória.")
        @Min(value = -1000000, message = "O ajuste mínimo permitido é -1000000.")
        @Max(value = 1000000, message = "O ajuste máximo permitido é 1000000.")
        Integer quantityChange
) {
}