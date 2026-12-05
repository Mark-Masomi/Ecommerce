package com.ecommerce.product_service;

import com.ecommerce.product_service.dto.CreateProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.dto.StockUpdateRequest;
import com.ecommerce.product_service.exception.InsufficientStockException;
import com.ecommerce.product_service.exception.ProductAlreadyExistsException;
import com.ecommerce.product_service.repository.ProductRepository;
import com.ecommerce.product_service.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
public class ProductServiceIntegrationTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
    }

    @Test
    @DisplayName("Integration: create product persists with calculated available")
    void createProduct_shouldPersistWithAvailableTrue() {
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("IPHONE15-001")
                .name("iPhone 15")
                .description("Flagship smartphone")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .build();

        ProductResponse response = productService.createProduct(request);

        assertThat(response.getId()).isNotNull();
        assertThat(response.getAvailable()).isTrue();
        assertThat(productRepository.findBySku("IPHONE15-001")).isPresent();
    }

    @Test
    @DisplayName("Integration: duplicate SKU is rejected and only one product exists")
    void createProduct_shouldRejectDuplicate() {
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("DUPLICATE")
                .name("First")
                .price(new BigDecimal("10.00"))
                .stockQuantity(1)
                .build();

        productService.createProduct(request);

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(ProductAlreadyExistsException.class);

        assertThat(productRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Integration: stock update persists and updates available")
    void updateStock_shouldPersistChanges() {
        ProductResponse created = productService.createProduct(
                CreateProductRequest.builder()
                        .sku("TEST-001")
                        .name("Test")
                        .price(new BigDecimal("10.00"))
                        .stockQuantity(10)
                        .build()
        );

        productService.updateStock(created.getId(), new StockUpdateRequest(-10));

        ProductResponse fetched = productService.getProductById(created.getId());
        assertThat(fetched.getStockQuantity()).isZero();
        assertThat(fetched.getAvailable()).isFalse();
    }

    @Test
    @DisplayName("Integration: cannot reduce stock below zero")
    void updateStock_shouldRejectBelowZero() {
        ProductResponse created = productService.createProduct(
                CreateProductRequest.builder()
                        .sku("TEST-002")
                        .name("Test")
                        .price(new BigDecimal("10.00"))
                        .stockQuantity(5)
                        .build()
        );

        assertThatThrownBy(() ->
                productService.updateStock(created.getId(), new StockUpdateRequest(-10)))
                .isInstanceOf(InsufficientStockException.class);

        ProductResponse fetched = productService.getProductById(created.getId());
        assertThat(fetched.getStockQuantity()).isEqualTo(5);
    }
}
