package br.com.bytestore.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.bytestore.catalog.category.CategoryRepository;
import br.com.bytestore.catalog.product.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();
    }

    @Test
    void shouldStartAtZeroAndAllowIncreasingAndDecreasingStock() throws Exception {
        String productId = createProduct();

        mockMvc.perform(get("/api/products/{productId}/stock", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(0));

        mockMvc.perform(patch("/api/products/{productId}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantityChange": 10
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));

        mockMvc.perform(patch("/api/products/{productId}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantityChange": -4
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(6));
    }

    @Test
    void shouldRejectAdjustmentThatWouldMakeStockNegative() throws Exception {
        String productId = createProduct();

        mockMvc.perform(patch("/api/products/{productId}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantityChange": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(5));

        mockMvc.perform(patch("/api/products/{productId}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantityChange": -6
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/products/{productId}/stock", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(5));
    }

    @Test
    void shouldRejectZeroOrMissingAdjustment() throws Exception {
        String productId = createProduct();

        mockMvc.perform(patch("/api/products/{productId}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantityChange": 0
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/products/{productId}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "quantityChange": null
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        mockMvc.perform(get(
                        "/api/products/{productId}/stock",
                        "550e8400-e29b-41d4-a716-446655440000"
                ))
                .andExpect(status().isNotFound());
    }

    private String createProduct() throws Exception {
        MvcResult categoryCreation = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Periféricos",
                                  "description": "Acessórios"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String categoryId = extractId(categoryCreation);

        MvcResult productCreation = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "MOU-001",
                                  "name": "Mouse sem fio",
                                  "description": "Produto para teste",
                                  "price": 129.90,
                                  "categoryId": "%s"
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andReturn();

        return extractId(productCreation);
    }

    private String extractId(MvcResult result) throws Exception {
        String response = result.getResponse().getContentAsString();
        return com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build()
                .readTree(response)
                .get("id")
                .asText();
    }
}