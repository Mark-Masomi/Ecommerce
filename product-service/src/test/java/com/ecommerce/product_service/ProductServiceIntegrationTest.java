package com.ecommerce.product_service;

import com.ecommerce.product_service.dto.CreateProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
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

}
