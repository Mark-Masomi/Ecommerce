package com.ecommerce.product_service.service;


import com.ecommerce.product_service.dto.CreateProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.dto.StockUpdateRequest;
import com.ecommerce.product_service.dto.UpdateProductRequest;
import com.ecommerce.product_service.exception.InsufficientStockException;
import com.ecommerce.product_service.exception.ProductAlreadyExistsException;
import com.ecommerce.product_service.exception.ProductNotFoundException;
import com.ecommerce.product_service.mapper.ProductMapper;
import com.ecommerce.product_service.model.Product;
import com.ecommerce.product_service.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product product;
    private ProductResponse productResponse;

    @BeforeEach
    void setUp(){
        product = Product.builder()
                .id(1L)
                .sku("IPHONE15-001")
                .name("iphone 15")
                .description("Flagship smartphone")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .available(true)
                .build();

        productResponse = ProductResponse.builder()
                .id(1L)
                .sku("IPHONE15-001")
                .name("iphone 15")
                .description("Flagship smartphone")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .available(true)
                .build();
    }

    // ==========================================================
    // CREATE
    // ==========================================================

    @Test
    @DisplayName("createProduct: should save product and return response")
    void createProduct_shouldSaveAndReturn(){
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("IPHONE15-001")
                .name("iphone 15")
                .description("Flagship smartphone")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .build();

        Product mappedEntity = Product.builder()
                .sku(request.getSku())
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .build();

        when(productRepository.existsBySku("IPHONE15-001")).thenReturn(false);
        when(productMapper.toEntity(request)).thenReturn(mappedEntity);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });
        when(productMapper.toResponse(any(Product.class))).thenReturn(productResponse
        );

        ProductResponse result = productService.createProduct(request);

        assertThat(result).isNotNull();
        assertThat(result.getSku()).isEqualTo("IPHONE15-001");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("createProduct: should throw ProductAlreadyExistsException on duplicate sku")
    void createProduct_shouldThrow_whenSkuExists(){
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("IPHONE15-001")
                .name("iphone 15")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(100)
                .build();

        when(productRepository.existsBySku("IPHONE15-001")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(request))
                .isInstanceOf(ProductAlreadyExistsException.class)
                .hasMessageContaining("IPHONE15-001");

        verify(productRepository , never()).save(any());
        verify(productMapper, never()).toEntity(any());
    }

    @Test
    @DisplayName("createProduct: service must set available (mapper does not)")
    void createProduct_shouldSetAvailableInService (){
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("IPHONE15-001")
                .name("iphone 15")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(5)
                .build();

        //Mapper returns entity without available - this is the mappers contract
        Product mappedEntity = Product.builder()
                .sku("IPHONE15-001")
                .name("iphone 15")
                .price(new BigDecimal("12990.00"))
                .stockQuantity(5)
                .available(null)
                .build();

        when(productRepository.existsBySku("IPHONE15-001")).thenReturn(false);
        when(productMapper.toEntity(request)).thenReturn(mappedEntity);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productMapper.toResponse(any(Product.class))).thenReturn(productResponse);

        productService.createProduct(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getAvailable())
                .as("service must calculate available = stockQuantity > 0")
                .isTrue();
    }

    @Test
    @DisplayName("createProduct: available should be false when stockQuantity is zero")
    void createProduct_shouldSetAvailableFalse_whenStockIsZero () {
        CreateProductRequest request = CreateProductRequest.builder()
                .sku("OUT-OF-STOCK")
                .name("Out of stock")
                .price(new BigDecimal("10.00"))
                .stockQuantity(0)
                .build();

        Product mappedEntity = Product.builder()
                .sku("OUT-OF-STOCK")
                .name("Out of stock")
                .price(new BigDecimal("10.00"))
                .stockQuantity(0)
                .build();

        when(productRepository.existsBySku("OUT-OF-STOCK")).thenReturn(false);
        when(productMapper.toEntity(request)).thenReturn(mappedEntity);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productMapper.toResponse(any(Product.class))).thenReturn(productResponse);

        productService.createProduct(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getAvailable()).isFalse();
    }

    // ==========================================================
    // READ
    // ==========================================================

    @Test
    @DisplayName("getProductById: should return response when product exists")
    void getProductById_shouldReturn_whenFound () {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        ProductResponse result = productService.getProductById(1L);

        assertThat(result).isEqualTo(productResponse);
    }

    @Test
    @DisplayName("getProductById: should throw ProductNotFoundException when missing")
    void getProductById_shouldThrow_whenNotFound(){
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("id: 99");
    }

    @Test
    @DisplayName("getProductBySku: should return response when SKU exists")
    void getProductBySku_shouldReturn_whenFound (){
        when(productRepository.findBySku("IPHONE15-001")).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        ProductResponse result = productService.getProductBySku("IPHONE15-001");

        assertThat(result.getSku()).isEqualTo("IPHONE15-001");
    }

    @Test
    @DisplayName("getProductBySku: should throw when SKU not found")
    void getProductBySku_shouldThrow_whenNotFound(){
        when(productRepository.findBySku("UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductBySku("UNKNOWN"))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("SKU: UNKNOWN");
    }

    @Test
    @DisplayName("getStock: should return stock quantity")
    void getStock_shouldReturnQuantity(){
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Integer stock = productService.getStock(1L);

        assertThat(stock).isEqualTo(100);
    }

    @Test
    @DisplayName("getAllProducts: should map every entity to response")
    void getAllProducts_shouldMapAll () {
        Product second = Product.builder()
                .id(2L)
                .sku("SAMSUNG-S24")
                .name("Samsung galaxy s24")
                .price(new BigDecimal("9990.00"))
                .stockQuantity(50)
                .available(true)
                .build();

        when(productRepository.findAll()).thenReturn(List.of(product, second));
        when(productMapper.toResponse(product)).thenReturn(productResponse);
        when(productMapper.toResponse(second)).thenReturn(productResponse);

        List<ProductResponse> result = productService.getAllProducts();

        assertThat(result).hasSize(2);
        verify(productMapper, times(2)).toResponse(any(Product.class));
     }

    // ==========================================================
    // UPDATE
    // ==========================================================

    @Test
    @DisplayName("updateProduct: should update managed entity and recalculate available")
    void updateProduct_shouldUpdateAndRecalculateAvailable() {

        UpdateProductRequest request = UpdateProductRequest.builder()
                .name("iPhone 15 pro")
                .description("updated")
                .price(new BigDecimal("14990.00"))
                .stockQuantity(0)
                .build();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        // Simulate the mapper updating the entity
        doAnswer(invocation -> {
            Product entity = invocation.getArgument(0);
            UpdateProductRequest updateRequest = invocation.getArgument(1);

            entity.setName(updateRequest.getName());
            entity.setDescription(updateRequest.getDescription());
            entity.setPrice(updateRequest.getPrice());
            entity.setStockQuantity(updateRequest.getStockQuantity());

            return null;
        }).when(productMapper).updateEntity(product, request);

        // Execute
        productService.updateProduct(1L, request);

        // Verify mapper was called
        verify(productMapper).updateEntity(product, request);

        // Verify availability was recalculated
        assertThat(product.getStockQuantity()).isZero();
        assertThat(product.getAvailable()).isFalse();
    }

    @Test
    @DisplayName("updateProduct: should throw when product not found")
    void updateProduct_shouldThrow_whenNotFound(){

        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        UpdateProductRequest request = UpdateProductRequest.builder()
                .name("X")
                .price(new BigDecimal("1.00"))
                .stockQuantity(1)
                .build();

        assertThatThrownBy(() -> productService.updateProduct(99L,request))
                .isInstanceOf(ProductNotFoundException.class);
    }

    // ==========================================================
    // STOCK UPDATE
    // ==========================================================

    @Test
    @DisplayName("updateStock: should decrease stock and keep available true")
    void updateStock_shouldDecreaseStock(){
        StockUpdateRequest request = new StockUpdateRequest(-10);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        productService.updateStock(1L, request);

        assertThat(product.getStockQuantity()).isEqualTo(90);
        assertThat(product.getAvailable()).isTrue();
    }

    @Test
    @DisplayName("updateStock: should increase stock")
    void updateStock_shouldIncreaseStock() {
        StockUpdateRequest request = new StockUpdateRequest(5);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        productService.updateStock(1L, request);

        assertThat(product.getStockQuantity()).isEqualTo(105);
    }

    @Test
    @DisplayName("updateStock: available should become false when stock reaches zero")
    void updateStock_shouldSetAvailableFalse_whenStockReachesZero() {
        StockUpdateRequest request = new StockUpdateRequest(-100);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        productService.updateStock(1L, request);

        assertThat(product.getStockQuantity()).isZero();
        assertThat(product.getAvailable()).isFalse();
    }

    @Test
    @DisplayName("updateStock: should throw InsufficientStockException when new stock would be negative")
    void updateStock_shouldThrow_whenGoingBelowZero() {
        StockUpdateRequest request = new StockUpdateRequest(-101);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> productService.updateStock(1L, request))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("below 0");

        // Stock must not be mutated on failure
        assertThat(product.getStockQuantity()).isEqualTo(100);
    }

    @Test
    @DisplayName("updateStock: should throw ProductNotFoundException when product missing")
    void updateStock_shouldThrow_whenProductNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateStock(99L, new StockUpdateRequest(1)))
                .isInstanceOf(ProductNotFoundException.class);
    }

    // ==========================================================
    // DELETE
    // ==========================================================

    @Test
    @DisplayName("deleteProduct: should delete when product exists")
    void deleteProduct_shouldDelete() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deleteProduct(1L);

        verify(productRepository).delete(product);
    }

    @Test
    @DisplayName("deleteProduct: should throw when product not found")
    void deleteProduct_shouldThrow_whenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.deleteProduct(99L))
                .isInstanceOf(ProductNotFoundException.class);

        verify(productRepository, never()).delete(any());
    }
}
