package br.com.bytestore.inventory;

import br.com.bytestore.inventory.dto.StockAdjustmentRequest;
import br.com.bytestore.inventory.dto.StockResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products/{productId}/stock")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public StockResponse findByProductId(@PathVariable UUID productId) {
        return inventoryService.findByProductId(productId);
    }

    @PatchMapping
    public StockResponse adjust(
            @PathVariable UUID productId,
            @Valid @RequestBody StockAdjustmentRequest request
    ) {
        return inventoryService.adjust(productId, request);
    }
}