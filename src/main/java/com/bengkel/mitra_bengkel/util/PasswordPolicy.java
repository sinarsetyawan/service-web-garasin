package com.bengkel.mitra_bengkel.util;

import com.bengkel.mitra_bengkel.exception.BusinessException;

import java.util.Set;

/**
 * Kebijakan password bersama sisi server. HARUS konsisten dengan util frontend
 * {@code ui-bengkel/src/lib/passwordPolicy.ts}:
 * panjang 10–15, wajib huruf besar + huruf kecil + angka, tolak password sangat umum.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_LENGTH = 15;

    private PasswordPolicy() {
    }

    // Password paling umum (lowercase). Ditolak apa pun kombinasi kapitalnya.
    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "password", "password1", "password12", "password123", "password1234",
            "passw0rd", "passw0rd123", "p@ssw0rd", "p@ssword123", "passwordpassword",
            "1234567890", "12345678901", "123456789012", "1234567890123",
            "0123456789", "qwerty123", "qwerty1234", "qwertyuiop", "qwerty12345",
            "asdfghjkl", "zxcvbnm123", "1q2w3e4r5t", "1qaz2wsx3edc", "q1w2e3r4t5",
            "admin123", "admin1234", "administrator", "administrator1", "root1234",
            "welcome123", "welcome1234", "letmein123", "iloveyou123", "sunshine123",
            "monkey12345", "football123", "baseball123", "dragon12345", "master1234",
            "superman123", "batman12345", "trustno1234", "whatever123", "freedom123",
            "abcd123456", "abcdefghij", "abc12345678", "aaaaaaaaaa", "aaaaaaaaaaaa",
            "garasin123", "bengkel123", "bengkel1234", "indonesia123", "jakarta123",
            "test1234567", "testing1234", "user1234567", "default1234", "changeme123",
            "secret12345", "password!23", "pass12345678", "login123456", "access1234",
            "qazwsxedc123", "zaq12wsx3edc", "1234qwerasdf", "asdf12345678", "poiuytrewq1"
    );

    /**
     * Validasi password terhadap kebijakan. Lempar {@link BusinessException}
     * dengan pesan Indonesia bila tidak valid.
     */
    public static void validate(String pw) {
        if (pw == null || pw.length() < MIN_LENGTH) {
            throw new BusinessException("Password minimal " + MIN_LENGTH + " karakter");
        }
        if (pw.length() > MAX_LENGTH) {
            throw new BusinessException("Password maksimal " + MAX_LENGTH + " karakter");
        }
        if (!pw.matches(".*[a-z].*")) {
            throw new BusinessException("Password wajib mengandung huruf kecil");
        }
        if (!pw.matches(".*[A-Z].*")) {
            throw new BusinessException("Password wajib mengandung huruf besar");
        }
        if (!pw.matches(".*[0-9].*")) {
            throw new BusinessException("Password wajib mengandung angka");
        }
        if (COMMON_PASSWORDS.contains(pw.toLowerCase())) {
            throw new BusinessException("Password terlalu umum, gunakan yang lebih sulit ditebak");
        }
    }
}
