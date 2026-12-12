package com.bengkel.mitra_bengkel.exception;

import com.bengkel.mitra_bengkel.dto.response.BaseResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import java.util.concurrent.ExecutionException;

/**
 * Global Exception Handler untuk menangani semua exception
 * dan memberikan response yang konsisten
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Menangani validation error dari @Valid @RequestBody (mis. field @NotBlank kosong).
     * Override default Spring "Invalid request content." agar response menyebut field mana
     * yang gagal, dalam format BaseResponse yang konsisten.
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("; "));
        log.warn("Validation error pada request body: {}", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error("Data tidak valid", detail));
    }

    private String formatFieldError(FieldError error) {
        return error.getField() + ": " + error.getDefaultMessage();
    }

    /**
     * Menangani exception umum
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponse<Object>> handleGenericException(
            Exception ex, WebRequest request) {
        log.error("Unexpected error occurred: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.error("Terjadi kesalahan sistem", ex.getMessage()));
    }

    /**
     * Menangani ExecutionException dari async operations
     */
    @ExceptionHandler(ExecutionException.class)
    public ResponseEntity<BaseResponse<Object>> handleExecutionException(
            ExecutionException ex, WebRequest request) {
        log.error("Execution error occurred: {}", ex.getMessage(), ex);
        
        // Ambil cause dari ExecutionException
        Throwable cause = ex.getCause();
        String errorMessage = cause != null ? cause.getMessage() : ex.getMessage();
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.error("Gagal memproses permintaan async", errorMessage));
    }

    /**
     * Menangani InterruptedException dari async operations
     */
    @ExceptionHandler(InterruptedException.class)
    public ResponseEntity<BaseResponse<Object>> handleInterruptedException(
            InterruptedException ex, WebRequest request) {
        log.error("Thread interrupted: {}", ex.getMessage(), ex);
        
        // Restore interrupted status
        Thread.currentThread().interrupt();
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.error("Proses terinterupsi", "Operasi dibatalkan"));
    }

    /**
     * Menangani validation errors
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<BaseResponse<Object>> handleConstraintViolationException(
            ConstraintViolationException ex, WebRequest request) {
        log.error("Validation error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error("Data tidak valid", ex.getMessage()));
    }

    /**
     * Menangani IllegalArgumentException
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<BaseResponse<Object>> handleIllegalArgumentException(
            IllegalArgumentException ex, WebRequest request) {
        log.error("Invalid argument: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error("Parameter tidak valid", ex.getMessage()));
    }

    /**
     * Menangani RuntimeException
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<BaseResponse<Object>> handleRuntimeException(
            RuntimeException ex, WebRequest request) {
        log.error("Runtime error occurred: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.error("Terjadi kesalahan runtime", ex.getMessage()));
    }

    /**
     * Menangani kuota walk-in penuh yang bisa di-override user (HTTP 422)
     */
    @ExceptionHandler(QuotaWarningException.class)
    public ResponseEntity<BaseResponse<Object>> handleQuotaWarningException(
            QuotaWarningException ex, WebRequest request) {
        log.warn("Quota warning (walk-in): {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(BaseResponse.error("Kuota penuh", ex.getMessage()));
    }

    /**
     * Menangani sesi yang melewati batas absolut (lihat SessionExpiredException).
     * Safety net — endpoint /refresh sendiri menangkap ini secara eksplisit supaya
     * bisa clear cookie, karena handler global ini tidak punya akses HttpServletResponse.
     */
    @ExceptionHandler(SessionExpiredException.class)
    public ResponseEntity<BaseResponse<Object>> handleSessionExpiredException(
            SessionExpiredException ex, WebRequest request) {
        log.warn("Session expired (absolute cap): {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(BaseResponse.error("Sesi telah berakhir", ex.getMessage()));
    }

    /**
     * Menangani custom business exceptions
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<BaseResponse<Object>> handleBusinessException(
            BusinessException ex, WebRequest request) {
        log.warn("Business logic error: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(BaseResponse.error("Kesalahan bisnis", ex.getMessage()));
    }

    /**
     * Menangani resource not found exceptions
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<BaseResponse<Object>> handleResourceNotFoundException(
            ResourceNotFoundException ex, WebRequest request) {
        log.warn("Resource not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(BaseResponse.error("Data tidak ditemukan", ex.getMessage()));
    }
}