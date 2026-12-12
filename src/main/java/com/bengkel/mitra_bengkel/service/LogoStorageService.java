package com.bengkel.mitra_bengkel.service;

import com.bengkel.mitra_bengkel.exception.BusinessException;
import com.luciad.imageio.webp.WebPWriteParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Iterator;

/**
 * Menyimpan logo perusahaan sebagai file WebP.
 *
 * Alur: UI kirim base64 (PNG/JPEG) -> di-decode -> di-encode ulang ke WebP (lossy, quality 0.8)
 * -> disimpan ke direktori upload dengan nama {baseName}.webp. Yang disimpan di DB hanya
 * path publik ({@code /api/perusahaan/logo/{file}.webp}) yang bisa di-render langsung oleh UI.
 */
@Service
@Slf4j
public class LogoStorageService {

    /** Prefix URL publik untuk serve logo (lihat PerusahaanController & WebConfig). */
    public static final String PUBLIC_PREFIX = "/api/perusahaan/logo/";

    private static final float QUALITY = 0.85f;
    private static final int MAX_INPUT_BYTES = 2 * 1024 * 1024; // 2 MB
    private static final int MAX_DIMENSION = 2000;              // anti decompression bomb
    private static final java.util.Set<String> ALLOWED_MIME = java.util.Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp");

    private final Path uploadDir;

    public LogoStorageService(@Value("${app.logo.upload-dir:uploads/logo}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * Konversi data URL base64 -> file WebP, kembalikan path publiknya.
     *
     * @param base64DataUrl mis. "data:image/png;base64,AAAA..."
     * @param baseName      nama file tanpa ekstensi (akan di-sanitasi)
     */
    public String storeWebp(String base64DataUrl, String baseName) {
        try {
            // Validasi MIME dari prefix data URL (allowlist) — jangan percaya client.
            if (base64DataUrl.startsWith("data:")) {
                int semi = base64DataUrl.indexOf(';');
                String mime = semi > 5 ? base64DataUrl.substring(5, semi).toLowerCase() : "";
                if (!ALLOWED_MIME.contains(mime)) {
                    throw new BusinessException("Tipe gambar logo tidak diizinkan");
                }
            }

            String base64 = base64DataUrl.contains(",")
                    ? base64DataUrl.substring(base64DataUrl.indexOf(',') + 1)
                    : base64DataUrl;
            byte[] bytes = Base64.getDecoder().decode(base64.trim());

            // Cap ukuran payload sebelum decode lebih lanjut.
            if (bytes.length > MAX_INPUT_BYTES) {
                throw new BusinessException("Ukuran gambar logo terlalu besar (maks 2 MB)");
            }

            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                throw new BusinessException("Format gambar logo tidak dikenali");
            }
            // Cap dimensi — cegah decompression bomb.
            if (image.getWidth() > MAX_DIMENSION || image.getHeight() > MAX_DIMENSION) {
                throw new BusinessException("Dimensi gambar logo terlalu besar (maks 2000px)");
            }

            Files.createDirectories(uploadDir);
            String filename = sanitize(baseName) + ".webp";
            Path target = uploadDir.resolve(filename);

            Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType("image/webp");
            if (!writers.hasNext()) {
                throw new BusinessException("Encoder WebP tidak tersedia di server");
            }
            ImageWriter writer = writers.next();
            try {
                WebPWriteParam param = new WebPWriteParam(writer.getLocale());
                param.setCompressionMode(WebPWriteParam.MODE_EXPLICIT);
                param.setCompressionType(param.getCompressionTypes()[WebPWriteParam.LOSSY_COMPRESSION]);
                param.setCompressionQuality(QUALITY);
                try (ImageOutputStream ios = ImageIO.createImageOutputStream(target.toFile())) {
                    writer.setOutput(ios);
                    writer.write(null, new IIOImage(image, null, null), param);
                }
            } finally {
                writer.dispose();
            }

            log.info("Logo disimpan: {}", target);
            return PUBLIC_PREFIX + filename;
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Data logo (base64) tidak valid");
        } catch (IOException e) {
            log.error("Gagal menyimpan logo WebP", e);
            throw new BusinessException("Gagal menyimpan logo: " + e.getMessage());
        }
    }

    /** Hapus file logo berdasarkan path publik atau nama file. Diam bila tidak ada. */
    public void delete(String pathOrFilename) {
        if (pathOrFilename == null || pathOrFilename.isBlank()) return;
        try {
            String filename = pathOrFilename.substring(pathOrFilename.lastIndexOf('/') + 1);
            if (filename.isBlank() || filename.contains("..")) return;
            Path target = uploadDir.resolve(filename).normalize();
            if (!target.startsWith(uploadDir)) return;
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("Gagal menghapus logo lama: {}", pathOrFilename, e);
        }
    }

    /** Resolusi aman file untuk endpoint serve (cegah path traversal). null bila tidak valid. */
    public Path resolveForServe(String filename) {
        if (filename == null || filename.isBlank()
                || filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
            return null;
        }
        Path target = uploadDir.resolve(filename).normalize();
        return target.startsWith(uploadDir) ? target : null;
    }

    private String sanitize(String name) {
        String s = (name == null ? "" : name).replaceAll("[^A-Za-z0-9_-]", "_");
        return s.isBlank() ? "logo" : s;
    }
}
