package br.com.bytestore.order;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class OrderApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private String categoryId;

    @BeforeEach
    void cleanDatabase() throws Exception {
        orderRepository.deleteAllInBatch();
        productRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();

        MvcResult categoryResult = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Perifericos", "description": "Acessorios"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        categoryId = extractId(categoryResult);
    }

    @Test
    void shouldCreateOrderSnapshotPricesAndDecreaseStock() throws Exception {
        String productId = createProduct("MOU-001", "Mouse sem fio", "129.90");
        adjustStock(productId, 10);

        MvcResult result = mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {"productId": "%s", "quantity": 2}
                                  ]
                                }
                                """.formatted(productId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(259.80))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].unitPrice").value(129.90))
                .andExpect(jsonPath("$.items[0].subtotal").value(259.80))
                .andExpect(jsonPath("$.items[0].sku").value("MOU-001"))
                .andExpect(jsonPath("$.items[0].productName").value("Mouse sem fio"))
                .andReturn();

        String orderId = extractId(result);

        mockMvc.perform(get("/api/products/{id}/stock", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(8));

        mockMvc.perform(put("/api/products/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "MOU-001",
                                  "name": "Mouse atualizado",
                                  "description": "Novo modelo",
                                  "price": 199.90,
                                  "categoryId": "%s"
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].productName").value("Mouse sem fio"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(129.90))
                .andExpect(jsonPath("$.total").value(259.80));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(orderId));
    }

    @Test
    void shouldRollbackEntireOrderWhenAnyProductHasInsufficientStock() throws Exception {
        String firstProductId = createProduct("MOU-001", "Mouse", "100.00");
        String secondProductId = createProduct("KEY-001", "Teclado", "200.00");
        adjustStock(firstProductId, 5);
        adjustStock(secondProductId, 1);

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {"productId": "%s", "quantity": 2},
                                    {"productId": "%s", "quantity": 2}
                                  ]
                                }
                                """.formatted(firstProductId, secondProductId)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/products/{id}/stock", firstProductId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(5));

        mockMvc.perform(get("/api/products/{id}/stock", secondProductId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(1));

        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectDuplicateProductsAndInvalidOrderItems() throws Exception {
        String productId = createProduct("MOU-001", "Mouse", "100.00");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {"productId": "%s", "quantity": 1},
                                    {"productId": "%s", "quantity": 1}
                                  ]
                                }
                                """.formatted(productId, productId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\": []}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {"productId": "%s", "quantity": 0}
                                  ]
                                }
                                """.formatted(productId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundForMissingProductAndOrder() throws Exception {
        String missingId = "550e8400-e29b-41d4-a716-446655440000";

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {"productId": "%s", "quantity": 1}
                                  ]
                                }
                                """.formatted(missingId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/orders/{id}", missingId))
                .andExpect(status().isNotFound());
    }

    private String createProduct(String sku, String name, String price) throws Exception {
        MvcResult productResult = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "%s",
                                  "name": "%s",
                                  "description": "Produto para teste",
                                  "price": %s,
                                  "categoryId": "%s"
                                }
                                """.formatted(sku, name, price, categoryId)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractId(productResult);
    }

    private void adjustStock(String productId, int quantity) throws Exception {
        mockMvc.perform(patch("/api/products/{id}/stock", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"quantityChange": %d}
                                """.formatted(quantity)))
                .andExpect(status().isOk());
    }

    private String extractId(MvcResult result) throws Exception {
        return com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build()
                .readTree(result.getResponse().getContentAsString())
                .get("id")
                .asText();
    }
}
