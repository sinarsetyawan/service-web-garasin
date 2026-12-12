package com.bengkel.mitra_bengkel.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Generic API Response DTO untuk konsistensi response
 * 
 * @param <T> Tipe data yang akan dikembalikan
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BaseResponse<T> {

    /**
     * Status response (true untuk sukses, false untuk gagal)
     */
    private Boolean status;

    /**
     * Pesan response
     */
    private String message;

    /**
     * Data response (null jika gagal)
     */
    private T data;

    /**
     * Method untuk membuat response sukses
     * 
     * @param message Pesan sukses
     * @param data    Data response
     * @return BaseResponse dengan status sukses
     */
    public static <T> BaseResponse<T> success(String message, T data) {
        return BaseResponse.<T>builder()
                .status(true)
                .message(message)
                .data(data)
                .build();
    }

    /**
     * Method untuk membuat response sukses tanpa data
     * 
     * @param message Pesan sukses
     * @return BaseResponse dengan status sukses
     */
    public static <T> BaseResponse<T> success(String message) {
        return BaseResponse.<T>builder()
                .status(true)
                .message(message)
                .build();
    }

    /**
     * Method untuk membuat response gagal
     * 
     * @param message Pesan error
     * @param error   Detail error
     * @return BaseResponse dengan status gagal
     */
    public static <T> BaseResponse<T> error(String message, String error) {
        return BaseResponse.<T>builder()
                .status(false)
                .message(error != null ? error : message)
                .build();
    }

    /**
     * Method untuk membuat response gagal tanpa detail error
     * 
     * @param message Pesan error
     * @return BaseResponse dengan status gagal
     */
    public static <T> BaseResponse<T> error(String message) {
        return BaseResponse.<T>builder()
                .status(false)
                .message(message)
                .build();
    }
}