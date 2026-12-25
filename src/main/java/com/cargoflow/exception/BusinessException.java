package com.cargoflow.exception;

/**
 * İş kurallarına aykırı durumlarda son kullanıcıya anlaşılır mesaj taşımak için kullanılır.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
