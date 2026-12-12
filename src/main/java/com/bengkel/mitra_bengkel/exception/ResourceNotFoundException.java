package com.bengkel.mitra_bengkel.exception;

/**
 * Exception untuk resource yang tidak ditemukan
 */
public class ResourceNotFoundException extends RuntimeException {
    
    public ResourceNotFoundException(String message) {
        super(message);
    }
    
    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}