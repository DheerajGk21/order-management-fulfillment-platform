package com.omfp.product_service.exception;

/** Signals that a requested product resource does not exist. */
public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(Long id) {
        super("Product with id " + id + " was not found");
    }
}
