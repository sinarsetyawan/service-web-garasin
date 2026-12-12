package com.bengkel.mitra_bengkel.exception;

/**
 * Sesi melewati batas absolut (mis. 7 hari sejak login pertama), walau
 * refresh token individual masih valid secara sliding-window.
 */
public class SessionExpiredException extends RuntimeException {
    public SessionExpiredException(String message) {
        super(message);
    }
}
