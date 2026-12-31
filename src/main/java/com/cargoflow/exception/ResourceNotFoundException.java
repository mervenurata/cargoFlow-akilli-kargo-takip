package com.cargoflow.exception;

/**
 * İstenen kaynak sistemde bulunamadığında fırlatılır.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
