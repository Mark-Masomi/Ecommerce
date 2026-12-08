package com.ecommerce.product_service.controller;

import com.ecommerce.product_service.dto.CreateProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.dto.UpdateProductRequest;
import com.ecommerce.product_service.exception.InsufficientStockException;
import com.ecommerce.product_service.exception.ProductAlreadyExistsException;
import com.ecommerce.product_service.exception.ProductNotFoundException;
import com.ecommerce.product_service.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
public class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    private ProductResponse sampleResponse() {
        return ProductResponse.builder()
                .id(1L)
                .sku("IPHONE15-001")
                .name("iPhone 15")
                .description("Flagship")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .available(true)
                .build();
    }

    // ==========================================================
    // GET
    // ==========================================================

    @Test
    @DisplayName("GET /api/products: should return 200 with list")
    void getAll_shouldReturn200() throws Exception {
        when(productService.getAllProducts()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("IPHONE15-001"))
                .andExpect(jsonPath("$[0].available").value(true));
    }

    @Test
    @DisplayName("GET /api/products/{id}: should return 200 when found")
    void getById_shouldReturn200() throws Exception {
        when(productService.getProductById(1L)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.sku").value("IPHONE15-001"));
    }

    @Test
    @DisplayName("GET /api/products/{id}: should return 404 when not found")
    void getById_shouldReturn404() throws Exception {
        when(productService.getProductById(99L))
                .thenThrow(new ProductNotFoundException("Product not found with id: 99"));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("id: 99")));
    }

    @Test
    @DisplayName("GET /api/products/sku/{sku}: should return 200 when found")
    void getBySku_shouldReturn200() throws Exception {
        when(productService.getProductBySku("IPHONE15-001")).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/products/sku/IPHONE15-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("IPHONE15-001"));
    }

    @Test
    @DisplayName("GET /api/products/{id}/stock: should return stock quantity")
    void getStock_shouldReturnQuantity() throws Exception {
        when(productService.getStock(1L)).thenReturn(100);

        mockMvc.perform(get("/api/products/1/stock"))
                .andExpect(status().isOk())
                .andExpect(content().string("100"));
    }

    // ==========================================================
    // CREATE
    // ==========================================================

    @Test
    @DisplayName("POST /api/products: should return 201 with response")
    void create_shouldReturn201() throws Exception {
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("IPHONE15-001")
                .name("iPhone 15")
                .description("Flagship")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .build();

        when(productService.createProduct(any())).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("IPHONE15-001"))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    @DisplayName("POST /api/products: should return 400 when SKU is blank")
    void create_shouldReturn400_whenSkuBlank() throws Exception {
        String body = """
                {
                  "sku": "",
                  "name": "iPhone",
                  "price": 100.00,
                  "stockQuantity": 1
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("sku")));
    }

    @Test
    @DisplayName("POST /api/products: should return 400 when price is negative")
    void create_shouldReturn400_whenPriceNegative() throws Exception {
        String body = """
                {
                  "sku": "ABC-123",
                  "name": "iPhone",
                  "price": -1.00,
                  "stockQuantity": 1
                }
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("price")));
    }

    @Test
    @DisplayName("POST /api/products: should return 409 on duplicate SKU")
    void create_shouldReturn409_whenDuplicateSku() throws Exception {
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("IPHONE15-001")
                .name("iPhone 15")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .build();

        when(productService.createProduct(any()))
                .thenThrow(new ProductAlreadyExistsException("Product already exists with sku: IPHONE15-001"));

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("IPHONE15-001")));
    }

    // ==========================================================
    // UPDATE
    // ==========================================================

    @Test
    @DisplayName("PUT /api/products/{id}: should return 200 on success")
    void update_shouldReturn200() throws Exception {
        UpdateProductRequest request = UpdateProductRequest.builder()
                .name("iPhone 15 Pro")
                .description("Updated")
                .price(new BigDecimal("14990.00"))
                .stockQuantity(50)
                .build();

        when(productService.updateProduct(eq(1L), any())).thenReturn(sampleResponse());

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("PUT /api/products/{id}: should return 404 when not found")
    void update_shouldReturn404() throws Exception {
        UpdateProductRequest request = UpdateProductRequest.builder()
                .name("X")
                .price(new BigDecimal("1.00"))
                .stockQuantity(1)
                .build();

        when(productService.updateProduct(eq(99L), any()))
                .thenThrow(new ProductNotFoundException("Product not found with id: 99"));

        mockMvc.perform(put("/api/products/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    // ==========================================================
    // STOCK UPDATE
    // ==========================================================

    @Test
    @DisplayName("PUT /api/products/{id}/stock: should return 200 on success")
    void updateStock_shouldReturn200() throws Exception {
        when(productService.updateStock(eq(1L), any())).thenReturn(sampleResponse());

        mockMvc.perform(put("/api/products/1/stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": -5}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("PUT /api/products/{id}/stock: should return 409 when stock would go negative")
    void updateStock_shouldReturn409_whenInsufficient() throws Exception {
        when(productService.updateStock(eq(1L), any()))
                .thenThrow(new InsufficientStockException("Cannot reduce stock below 0"));

        mockMvc.perform(put("/api/products/1/stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": -9999}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("below 0")));
    }

    @Test
    @DisplayName("PUT /api/products/{id}/stock: should return 409 on optimistic lock conflict")
    void updateStock_shouldReturn409_onOptimisticLock() throws Exception {
        when(productService.updateStock(eq(1L), any()))
                .thenThrow(new OptimisticLockingFailureException("version mismatch"));

        mockMvc.perform(put("/api/products/1/stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": -5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Concurrent modification")));
    }

    @Test
    @DisplayName("PUT /api/products/{id}/stock: should return 400 when quantityChange is null")
    void updateStock_shouldReturn400_whenQuantityNull() throws Exception {
        mockMvc.perform(put("/api/products/1/stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ==========================================================
    // DELETE
    // ==========================================================

    @Test
    @DisplayName("DELETE /api/products/{id}: should return 204")
    void delete_shouldReturn204() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /api/products/{id}: should return 404 when not found")
    void delete_shouldReturn404() throws Exception {
        org.mockito.Mockito.doThrow(new ProductNotFoundException("Product not found with id: 99"))
                .when(productService).deleteProduct(99L);

        mockMvc.perform(delete("/api/products/99"))
                .andExpect(status().isNotFound());
    }
}
