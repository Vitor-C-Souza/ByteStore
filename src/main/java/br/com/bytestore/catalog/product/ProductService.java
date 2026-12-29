package br.com.bytestore.catalog.product;

import br.com.bytestore.catalog.category.Category;
import br.com.bytestore.catalog.category.CategoryRepository;
import br.com.bytestore.catalog.product.dto.ProductRequest;
import br.com.bytestore.catalog.product.dto.ProductResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public ProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository
    ) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll()
                .stream()
                .map(ProductResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(UUID id) {
        return ProductResponse.from(getProduct(id));
    }

    public ProductResponse create(ProductRequest request) {
        String sku = request.sku().trim();

        if (productRepository.existsBySku(sku)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto com esse SKU."
            );
        }

        Category category = getCategory(request.categoryId());
        Product product = new Product(
                sku,
                request.name().trim(),
                request.description(),
                request.price(),
                category
        );

        return ProductResponse.from(productRepository.save(product));
    }

    public ProductResponse update(UUID id, ProductRequest request) {
        Product product = getProduct(id);
        String sku = request.sku().trim();

        if (productRepository.existsBySkuAndIdNot(sku, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto com esse SKU."
            );
        }

        Category category = getCategory(request.categoryId());
        product.update(
                sku,
                request.name().trim(),
                request.description(),
                request.price(),
                category
        );

        return ProductResponse.from(product);
    }

    public void delete(UUID id) {
        productRepository.delete(getProduct(id));
    }

    private Product getProduct(UUID id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado."
                ));
    }

    private Category getCategory(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Categoria não encontrada."
                ));
    }
}
