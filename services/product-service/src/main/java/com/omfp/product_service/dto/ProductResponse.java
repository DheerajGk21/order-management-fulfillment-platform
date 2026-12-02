package com.omfp.product_service.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Public product representation returned by the API, separate from the JPA entity
 * so persistence details are not exposed to clients.
 */
@Getter
@Builder
public class ProductResponse {
    private final Long id;
    private final String sku;
    private final String name;
    private final String description;
    private final BigDecimal price;
    private final OffsetDateTime createdAt;
    private final OffsetDateTime updatedAt;
}
