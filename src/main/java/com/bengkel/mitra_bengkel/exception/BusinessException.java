package com.bengkel.mitra_bengkel.exception;

/**
 * Exception untuk kesalahan logika bisnis
 */
public class BusinessException extends RuntimeException {
    
    public BusinessException(String message) {
        super(message);
    }
    
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}