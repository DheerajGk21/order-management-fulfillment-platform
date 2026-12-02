package com.omfp.product_service.service;

import com.omfp.product_service.dto.ProductRequest;
import com.omfp.product_service.dto.ProductResponse;
import com.omfp.product_service.entity.Product;
import com.omfp.product_service.exception.ProductConflictException;
import com.omfp.product_service.exception.ProductNotFoundException;
import com.omfp.product_service.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductResponse create(ProductRequest request) {
        // Give a clear conflict response early; the database constraint still protects concurrent requests.
        if (productRepository.existsBySkuIgnoreCase(request.getSku())) {
            throw new ProductConflictException("A product with this SKU already exists.");
        }

        Product product = new Product();
        apply(request, product);
        return toResponse(saveHandlingDuplicateSku(product));
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        return toResponse(findProduct(id));  // findProduct() is reused in multiple methods
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAll() {
        return productRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream().map(this::toResponse).toList();
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findProduct(id);
        // A product may keep its own SKU, but it cannot take another product's SKU.
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(request.getSku(), id)) {
            throw new ProductConflictException("A product with this SKU already exists.");
        }

        apply(request, product);
        return toResponse(saveHandlingDuplicateSku(product));
    }

    public void delete(Long id) {
        productRepository.delete(findProduct(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(String query) {
        String term = query.trim();
        if (term.isEmpty()) {
            throw new IllegalArgumentException("Search query must not be blank.");
        }

        // Match partial text in either catalog name or SKU without case sensitivity.
        return productRepository.findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(term, term)
                .stream().map(this::toResponse).toList();
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    // Save Product to Database. Also handle duplicate SKU.
    private Product saveHandlingDuplicateSku(Product product) {
        try {
            // Flush here so a concurrent duplicate-SKU insert fails inside this method.
            return productRepository.saveAndFlush(product);
        } catch (DataIntegrityViolationException exception) {
            throw new ProductConflictException("A product with this SKU already exists.");
        }
    }

    // Extract and set Product Values from Request object.
    private void apply(ProductRequest request, Product product) {
        product.setSku(request.getSku().trim());
        product.setName(request.getName().trim());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .sku(product.getSku())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
