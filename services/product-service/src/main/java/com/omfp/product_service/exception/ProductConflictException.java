package com.omfp.product_service.exception;

/** Signals a request that conflicts with an existing product, such as a duplicate SKU. */
public class ProductConflictException extends RuntimeException {
    public ProductConflictException(String message) {
        super(message);
    }
}
