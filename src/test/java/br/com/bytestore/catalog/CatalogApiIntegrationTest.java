package br.com.bytestore.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class CatalogApiIntegrationTest {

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
    void shouldCreateUpdateFindAndDeleteCategory() throws Exception {
        MvcResult creation = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Periféricos",
                                  "description": "Acessórios para computadores"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Periféricos"))
                .andReturn();

        String categoryId = extractId(creation);

        mockMvc.perform(get("/api/categories/{id}", categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Acessórios para computadores"));

        mockMvc.perform(put("/api/categories/{id}", categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Componentes",
                                  "description": "Peças para computadores"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Componentes"));

        mockMvc.perform(delete("/api/categories/{id}", categoryId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/categories/{id}", categoryId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldCreateFindUpdateAndDeleteProduct() throws Exception {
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
                        .content(productJson("MOU-001", "Mouse sem fio", "129.90", categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Mouse sem fio"))
                .andExpect(jsonPath("$.price").value(129.90))
                .andExpect(jsonPath("$.categoryName").value("Periféricos"))
                .andReturn();

        String productId = extractId(productCreation);

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("MOU-001"));

        mockMvc.perform(put("/api/products/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("MOU-001", "Mouse gamer", "159.90", categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mouse gamer"));
        mockMvc.perform(put("/api/products/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("MOU-001", "Mouse gamer", "159.999", categoryId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(159.90));

        mockMvc.perform(delete("/api/products/{id}", productId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/products/{id}", productId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectInvalidCategoryAndProductRequests() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " ",
                                  "description": "Categoria inválida"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "",
                                  "name": "Produto inválido",
                                  "description": "",
                                  "price": 0,
                                  "categoryId": "not-a-uuid"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/categories/{id}", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldPreventDeletingCategoryThatHasProducts() throws Exception {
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

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("MOU-002", "Mouse USB", "49.90", categoryId)))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/categories/{id}", categoryId))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldRejectDuplicateCategoryNameAfterTrimmingWhitespace() throws Exception {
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

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " Periféricos ",
                                  "description": "Categoria duplicada"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/categories/{id}", categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Periféricos",
                                  "description": "Descrição atualizada"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Periféricos"));
    }

    @Test
    void shouldRejectDuplicateProductSkuButAllowKeepingItsOwnSku() throws Exception {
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
                        .content(productJson("MOU-001", "Mouse sem fio", "129.90", categoryId)))
                .andExpect(status().isCreated())
                .andReturn();

        String productId = extractId(productCreation);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson(" MOU-001 ", "Outro mouse", "99.90", categoryId)))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/products/{id}", productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("MOU-001", "Mouse gamer", "159.90", categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("MOU-001"))
                .andExpect(jsonPath("$.name").value("Mouse gamer"));
    }

    private String extractId(MvcResult result) throws Exception {
        String response = result.getResponse().getContentAsString();
        return com.fasterxml.jackson.databind.json.JsonMapper.builder()
                .build()
                .readTree(response)
                .get("id")
                .asText();
    }

    private String productJson(String sku, String name, String price, String categoryId) {
        return """
                {
                  "sku": "%s",
                  "name": "%s",
                  "description": "Produto para teste",
                  "price": %s,
                  "categoryId": "%s"
                }
                """.formatted(sku, name, price, categoryId);
    }
}
