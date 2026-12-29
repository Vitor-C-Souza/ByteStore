package br.com.bytestore.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.bytestore.catalog.category.Category;
import br.com.bytestore.catalog.category.CategoryRepository;
import br.com.bytestore.catalog.product.Product;
import br.com.bytestore.catalog.product.ProductRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CatalogPersistenceTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();
    }

    @Test
    void shouldPersistProductLinkedToCategory() {
        Category category = categoryRepository.save(
                new Category("Periféricos", "Acessórios para computadores")
        );

        Product product = productRepository.save(
                new Product(
                        "MOU-001",
                        "Mouse sem fio",
                        "Mouse óptico USB",
                        new BigDecimal("129.90"),
                        category
                )
        );

        Product persistedProduct = productRepository.findById(product.getId())
                .orElseThrow();

        assertThat(persistedProduct.getName()).isEqualTo("Mouse sem fio");
        assertThat(persistedProduct.getPrice())
                .isEqualByComparingTo("129.90");
        assertThat(persistedProduct.getPrice().scale()).isEqualTo(2);
        assertThat(persistedProduct.getCategory().getId())
                .isEqualTo(category.getId());
    }
}
