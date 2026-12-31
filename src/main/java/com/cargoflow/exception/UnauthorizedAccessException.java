package com.cargoflow.exception;

/**
 * Kullanıcının yetkisi olmayan bir kayda erişmeye çalışması durumunda fırlatılır.
 */
public class UnauthorizedAccessException extends RuntimeException {
    public UnauthorizedAccessException(String message) {
        super(message);
    }
}
