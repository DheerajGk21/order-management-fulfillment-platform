package com.omfp.product_service.service;

import com.omfp.product_service.dto.ProductRequest;
import com.omfp.product_service.dto.ProductResponse;
import com.omfp.product_service.entity.Product;
import com.omfp.product_service.exception.ProductConflictException;
import com.omfp.product_service.exception.ProductNotFoundException;
import com.omfp.product_service.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private ProductRequest request;

    @BeforeEach
    void setUp() {
        request = new ProductRequest();
        request.setSku("  SKU-100  ");
        request.setName("  Desk Lamp  ");
        request.setDescription("Adjustable LED lamp");
        request.setPrice(new BigDecimal("29.95"));
    }

    @Test
    void createTrimsSkuAndNameAndReturnsSavedProduct() {
        when(productRepository.existsBySkuIgnoreCase("  SKU-100  ")).thenReturn(false);
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(7L);
            product.setCreatedAt(OffsetDateTime.parse("2025-01-01T10:00:00Z"));
            product.setUpdatedAt(OffsetDateTime.parse("2025-01-01T10:00:00Z"));
            return product;
        });

        ProductResponse response = productService.create(request);

        assertEquals(7L, response.getId());
        assertEquals("SKU-100", response.getSku());
        assertEquals("Desk Lamp", response.getName());
        assertEquals("Adjustable LED lamp", response.getDescription());
        assertEquals(new BigDecimal("29.95"), response.getPrice());
        assertNotNull(response.getCreatedAt());
        verify(productRepository).saveAndFlush(any(Product.class));
    }

    @Test
    void createRejectsExistingSkuWithoutSaving() {
        when(productRepository.existsBySkuIgnoreCase("  SKU-100  ")).thenReturn(true);

        assertThrows(ProductConflictException.class, () -> productService.create(request));

        verify(productRepository, never()).saveAndFlush(any(Product.class));
    }

    @Test
    void createMapsDatabaseDuplicateSkuToConflict() {
        when(productRepository.existsBySkuIgnoreCase("  SKU-100  ")).thenReturn(false);
        when(productRepository.saveAndFlush(any(Product.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate SKU"));

        assertThrows(ProductConflictException.class, () -> productService.create(request));
    }

    @Test
    void getByIdReturnsProductResponse() {
        Product product = product(11L, "SKU-11", "Chair");
        when(productRepository.findById(11L)).thenReturn(Optional.of(product));

        ProductResponse response = productService.getById(11L);

        assertEquals(11L, response.getId());
        assertEquals("Chair", response.getName());
    }

    @Test
    void getByIdThrowsWhenProductDoesNotExist() {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.getById(404L));
    }

    @Test
    void getAllRequestsAscendingIdSortAndMapsProducts() {
        when(productRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(product(1L, "SKU-1", "Book"), product(2L, "SKU-2", "Pen")));

        List<ProductResponse> responses = productService.getAll();

        assertEquals(2, responses.size());
        assertEquals("Book", responses.get(0).getName());
        assertEquals("Pen", responses.get(1).getName());
        ArgumentCaptor<Sort> sortCaptor = ArgumentCaptor.forClass(Sort.class);
        verify(productRepository).findAll(sortCaptor.capture());
        assertEquals(Sort.by(Sort.Direction.ASC, "id"), sortCaptor.getValue());
    }

    @Test
    void updatePreservesOwnSkuAndAppliesTrimmedRequestFields() {
        Product existing = product(5L, "SKU-100", "Old name");
        when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(productRepository.existsBySkuIgnoreCaseAndIdNot("  SKU-100  ", 5L)).thenReturn(false);
        when(productRepository.saveAndFlush(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.update(5L, request);

        assertEquals("SKU-100", response.getSku());
        assertEquals("Desk Lamp", response.getName());
        assertEquals(new BigDecimal("29.95"), response.getPrice());
        verify(productRepository).existsBySkuIgnoreCaseAndIdNot("  SKU-100  ", 5L);
    }

    @Test
    void updateRejectsSkuOwnedByAnotherProductWithoutSaving() {
        when(productRepository.findById(5L)).thenReturn(Optional.of(product(5L, "SKU-5", "Existing")));
        when(productRepository.existsBySkuIgnoreCaseAndIdNot("  SKU-100  ", 5L)).thenReturn(true);

        assertThrows(ProductConflictException.class, () -> productService.update(5L, request));

        verify(productRepository, never()).saveAndFlush(any(Product.class));
    }

    @Test
    void updateThrowsWhenProductDoesNotExist() {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.update(404L, request));

        verify(productRepository, never()).existsBySkuIgnoreCaseAndIdNot(any(), any());
    }

    @Test
    void deleteRemovesFoundProduct() {
        Product product = product(8L, "SKU-8", "Table");
        when(productRepository.findById(8L)).thenReturn(Optional.of(product));

        productService.delete(8L);

        verify(productRepository).delete(product);
    }

    @Test
    void deleteThrowsWhenProductDoesNotExist() {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.delete(404L));

        verify(productRepository, never()).delete(any(Product.class));
    }

    @Test
    void searchTrimsQueryAndMapsResults() {
        when(productRepository.findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(eq("lamp"), eq("lamp")))
                .thenReturn(List.of(product(3L, "SKU-3", "Lamp")));

        List<ProductResponse> responses = productService.search("  lamp  ");

        assertEquals(1, responses.size());
        assertEquals("Lamp", responses.get(0).getName());
    }

    @Test
    void searchRejectsBlankQueryBeforeCallingRepository() {
        assertThrows(IllegalArgumentException.class, () -> productService.search("  "));

        verify(productRepository, never())
                .findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(any(), any());
    }

    private Product product(Long id, String sku, String name) {
        Product product = new Product();
        product.setId(id);
        product.setSku(sku);
        product.setName(name);
        product.setDescription("Description for " + name);
        product.setPrice(new BigDecimal("10.00"));
        product.setCreatedAt(OffsetDateTime.parse("2025-01-01T10:00:00Z"));
        product.setUpdatedAt(OffsetDateTime.parse("2025-01-01T10:00:00Z"));
        return product;
    }
}
