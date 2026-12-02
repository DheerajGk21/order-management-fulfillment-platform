package com.omfp.product_service.repository;

import com.omfp.product_service.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Database access for products; Spring Data derives the search and SKU checks from method names. */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    // Search both user-facing product names and exact catalog identifiers by partial text.
    List<Product> findByNameContainingIgnoreCaseOrSkuContainingIgnoreCase(String name, String sku);

    // Pre-checks provide a friendly conflict response; the database unique constraint handles races.
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);     // Check if a product with same SKU and ID exists
}
