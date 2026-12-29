package br.com.bytestore.inventory.dto;

import br.com.bytestore.catalog.product.Product;
import java.util.UUID;

public record StockResponse(
        UUID productId,
        String sku,
        String productName,
        int quantity
) {

    public static StockResponse from(Product product) {
        return new StockResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getStockQuantity()
        );
    }
}