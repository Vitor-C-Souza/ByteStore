package br.com.bytestore.inventory;

import br.com.bytestore.catalog.product.Product;
import br.com.bytestore.catalog.product.ProductRepository;
import br.com.bytestore.inventory.dto.StockAdjustmentRequest;
import br.com.bytestore.inventory.dto.StockResponse;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class InventoryService {

    private final ProductRepository productRepository;

    public InventoryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public StockResponse findByProductId(UUID productId) {
        return StockResponse.from(getProduct(productId));
    }

    public StockResponse adjust(UUID productId, StockAdjustmentRequest request) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado."
                ));
        int quantityChange = request.quantityChange();

        if (quantityChange == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O ajuste de estoque não pode ser zero."
            );
        }

        long updatedQuantity = (long) product.getStockQuantity() + quantityChange;
        if (updatedQuantity < 0 || updatedQuantity > Integer.MAX_VALUE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O ajuste deixaria o estoque fora do intervalo permitido."
            );
        }

        product.updateStock((int) updatedQuantity);
        return StockResponse.from(product);
    }

    private Product getProduct(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado."
                ));
    }
}