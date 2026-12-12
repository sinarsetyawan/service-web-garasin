package com.bengkel.mitra_bengkel.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private static final Locale LOCALE_ID = new Locale("id", "ID");
    private static final String[] NAMA_BULAN = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private final ResendClient resendClient;

    @Async
    public void sendPasswordResetEmail(String to, String name, String resetUrl) {
        try {
            resendClient.sendHtml(to, "Reset Password — Mitra Bengkel", buildBody(name, resetUrl));
            log.info("Email reset password terkirim ke {}", to);
        } catch (Exception e) {
            log.error("Gagal mengirim email reset ke {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendTotpResetEmail(String to, String name, String resetUrl) {
        try {
            resendClient.sendHtml(to, "Reset 2FA (Google Authenticator) — Mitra Bengkel",
                    buildTotpResetBody(name, resetUrl));
            log.info("Email reset 2FA terkirim ke {}", to);
        } catch (Exception e) {
            log.error("Gagal mengirim email reset 2FA ke {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendEmailVerificationEmail(String to, String name, String verifyUrl) {
        try {
            resendClient.sendHtml(to, "Verifikasi Email — Mitra Bengkel",
                    buildVerificationBody(name, verifyUrl));
            log.info("Email verifikasi terkirim ke {}", to);
        } catch (Exception e) {
            log.error("Gagal mengirim email verifikasi ke {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendTemporaryPasswordEmail(String to, String name, String tempPassword, LocalDateTime expiredAt) {
        try {
            resendClient.sendHtml(to, "Password Sementara Akun Anda — Mitra Bengkel",
                    buildTemporaryPasswordBody(name, tempPassword, expiredAt));
            log.info("Email password sementara terkirim ke {}", to);
        } catch (Exception e) {
            log.error("Gagal mengirim email password sementara ke {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendEmailOtpEmail(String to, String name, String code) {
        try {
            resendClient.sendHtml(to, "Kode Verifikasi Email — Mitra Bengkel",
                    buildEmailOtpBody(name, code));
            log.info("Email kode OTP verifikasi terkirim ke {}", to);
        } catch (Exception e) {
            log.error("Gagal mengirim email kode OTP ke {}: {}", to, e.getMessage());
        }
    }

    @Async
    public void sendTagihanPlatformEmail(String to, String namaPerusahaan, String invoiceNumber,
                                         int periodeBulan, int periodeTahun, int totalTransaksi,
                                         BigDecimal totalFeePlatform, LocalDate jatuhTempo) {
        try {
            String periode = namaBulan(periodeBulan) + " " + periodeTahun;
            resendClient.sendHtml(to, "Tagihan Platform " + periode + " — Mitra Bengkel",
                    buildTagihanPlatformBody(namaPerusahaan, invoiceNumber, periode,
                            totalTransaksi, totalFeePlatform, jatuhTempo));
            log.info("Email tagihan platform terkirim ke {} (invoice {})", to, invoiceNumber);
        } catch (Exception e) {
            log.error("Gagal mengirim email tagihan platform ke {}: {}", to, e.getMessage());
        }
    }

    private String buildTagihanPlatformBody(String namaPerusahaan, String invoiceNumber, String periode,
                                            int totalTransaksi, BigDecimal totalFeePlatform, LocalDate jatuhTempo) {
        String safeName = (namaPerusahaan == null || namaPerusahaan.isBlank()) ? "Mitra" : namaPerusahaan;
        String jatuhTempoText = jatuhTempo == null
                ? "-"
                : jatuhTempo.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", LOCALE_ID));
        String feeText = formatRupiah(totalFeePlatform);
        return """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px;">
                  <h2 style="color: #1d4ed8;">Tagihan Platform %s</h2>
                  <p>Halo <b>%s</b>,</p>
                  <p>Berikut adalah tagihan platform Anda di <b>Mitra Bengkel</b> untuk periode <b>%s</b>.</p>
                  <table style="width:100%%;border-collapse:collapse;margin:20px 0;">
                    <tr>
                      <td style="padding:8px 0;color:#64748b;">Nomor Invoice</td>
                      <td style="padding:8px 0;text-align:right;font-weight:600;color:#0f172a;">%s</td>
                    </tr>
                    <tr>
                      <td style="padding:8px 0;color:#64748b;">Periode</td>
                      <td style="padding:8px 0;text-align:right;font-weight:600;color:#0f172a;">%s</td>
                    </tr>
                    <tr>
                      <td style="padding:8px 0;color:#64748b;">Jumlah Transaksi</td>
                      <td style="padding:8px 0;text-align:right;font-weight:600;color:#0f172a;">%d</td>
                    </tr>
                    <tr>
                      <td style="padding:8px 0;color:#64748b;">Jatuh Tempo</td>
                      <td style="padding:8px 0;text-align:right;font-weight:600;color:#b91c1c;">%s</td>
                    </tr>
                    <tr>
                      <td style="padding:14px 0 0;border-top:1px solid #e2e8f0;color:#0f172a;font-weight:700;">Total Tagihan</td>
                      <td style="padding:14px 0 0;border-top:1px solid #e2e8f0;text-align:right;font-weight:700;font-size:18px;color:#1d4ed8;">%s</td>
                    </tr>
                  </table>
                  <p>Silakan login ke <b>Mitra Bengkel</b> untuk melihat rincian dan melakukan pembayaran sebelum jatuh tempo.</p>
                  <p style="color:#64748b;font-size:13px;">Abaikan email ini jika Anda sudah melakukan pembayaran.</p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;" />
                  <p style="color:#94a3b8;font-size:12px;">Tim Mitra Bengkel</p>
                </div>
                """
                .formatted(periode, safeName, periode, invoiceNumber, periode,
                        totalTransaksi, jatuhTempoText, feeText);
    }

    private String namaBulan(int bulan) {
        return (bulan >= 1 && bulan <= 12) ? NAMA_BULAN[bulan - 1] : String.valueOf(bulan);
    }

    private String formatRupiah(BigDecimal amount) {
        BigDecimal safe = (amount == null) ? BigDecimal.ZERO : amount;
        NumberFormat nf = NumberFormat.getCurrencyInstance(LOCALE_ID);
        nf.setMaximumFractionDigits(0);
        return nf.format(safe);
    }

    private String buildEmailOtpBody(String name, String code) {
        String safeName = (name == null || name.isBlank()) ? "Pengguna" : name;
        return """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px;">
                  <h2 style="color: #1d4ed8;">Kode Verifikasi Email</h2>
                  <p>Halo <b>%s</b>,</p>
                  <p>Gunakan kode berikut untuk memverifikasi bahwa email ini aktif Anda gunakan di <b>Mitra Bengkel</b>:</p>
                  <p style="margin: 24px 0; text-align:center;">
                    <span style="display:inline-block;background:#f1f5f9;border:1px dashed #94a3b8;border-radius:8px;padding:14px 28px;font-family:monospace;font-size:28px;font-weight:700;letter-spacing:8px;color:#0f172a;">
                      %s
                    </span>
                  </p>
                  <p style="color:#b91c1c;font-weight:600;">Kode berlaku 10 menit.</p>
                  <p style="color:#64748b;font-size:13px;">Jangan bagikan kode ini kepada siapa pun. Jika Anda tidak mencoba masuk, abaikan email ini.</p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;" />
                  <p style="color:#94a3b8;font-size:12px;">Tim Mitra Bengkel</p>
                </div>
                """
                .formatted(safeName, code);
    }

    private String buildTemporaryPasswordBody(String name, String tempPassword, LocalDateTime expiredAt) {
        String safeName = (name == null || name.isBlank()) ? "Pelanggan" : name;
        String expiredText = expiredAt == null
                ? "1 hari"
                : expiredAt.format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"));
        return """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px;">
                  <h2 style="color: #1d4ed8;">Password Sementara</h2>
                  <p>Halo <b>%s</b>,</p>
                  <p>Akun Anda di <b>Mitra Bengkel</b> telah dibuat. Gunakan password sementara berikut untuk login:</p>
                  <p style="margin: 24px 0; text-align:center;">
                    <span style="display:inline-block;background:#f1f5f9;border:1px dashed #94a3b8;border-radius:8px;padding:14px 24px;font-family:monospace;font-size:22px;font-weight:700;letter-spacing:2px;color:#0f172a;">
                      %s
                    </span>
                  </p>
                  <p style="color:#b91c1c;font-weight:600;">Password ini berlaku sampai %s (1 hari).</p>
                  <p style="color:#64748b;font-size:13px;">Demi keamanan, segera ganti password Anda setelah berhasil login. Jangan bagikan password ini kepada siapa pun.</p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;" />
                  <p style="color:#94a3b8;font-size:12px;">Tim Mitra Bengkel</p>
                </div>
                """
                .formatted(safeName, tempPassword, expiredText);
    }

    private String buildBody(String name, String url) {
        String safeName = (name == null || name.isBlank()) ? "Pengguna" : name;
        return """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px;">
                  <h2 style="color: #1d4ed8;">Reset Password</h2>
                  <p>Halo <b>%s</b>,</p>
                  <p>Kami menerima permintaan reset password untuk akun Anda di <b>Mitra Bengkel</b>.</p>
                  <p style="margin: 24px 0;">
                    <a href="%s" style="background:#1d4ed8;color:#fff;padding:12px 20px;border-radius:6px;text-decoration:none;font-weight:600;">
                      Reset Password Sekarang
                    </a>
                  </p>
                  <p>Atau salin link berikut ke browser Anda:</p>
                  <p style="word-break:break-all;color:#475569;">%s</p>
                  <p style="color:#64748b;font-size:13px;">Link berlaku 1 jam. Jika Anda tidak meminta reset password, abaikan email ini — password Anda tidak akan berubah.</p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;" />
                  <p style="color:#94a3b8;font-size:12px;">Tim Mitra Bengkel</p>
                </div>
                """
                .formatted(safeName, url, url);
    }

    private String buildTotpResetBody(String name, String url) {
        String safeName = (name == null || name.isBlank()) ? "Pengguna" : name;
        return """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px;">
                  <h2 style="color: #1d4ed8;">Reset Autentikasi Dua Langkah (2FA)</h2>
                  <p>Halo <b>%s</b>,</p>
                  <p>Kami menerima permintaan untuk menonaktifkan <b>Google Authenticator (2FA)</b> pada akun SuperAdmin Anda di <b>Mitra Bengkel</b>, biasanya karena perangkat authenticator hilang atau diganti.</p>
                  <p style="margin: 24px 0;">
                    <a href="%s" style="background:#1d4ed8;color:#fff;padding:12px 20px;border-radius:6px;text-decoration:none;font-weight:600;">
                      Nonaktifkan 2FA Sekarang
                    </a>
                  </p>
                  <p>Atau salin link berikut ke browser Anda:</p>
                  <p style="word-break:break-all;color:#475569;">%s</p>
                  <p style="color:#64748b;font-size:13px;">Setelah 2FA dinonaktifkan, silakan login kembali lalu aktifkan ulang 2FA dengan perangkat baru. Link berlaku 1 jam. Jika Anda tidak meminta ini, abaikan email ini — 2FA Anda tetap aktif.</p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;" />
                  <p style="color:#94a3b8;font-size:12px;">Tim Mitra Bengkel</p>
                </div>
                """
                .formatted(safeName, url, url);
    }

    private String buildVerificationBody(String name, String url) {
        String safeName = (name == null || name.isBlank()) ? "Pengguna" : name;
        return """
                <div style="font-family: Arial, sans-serif; max-width: 560px; margin: 0 auto; padding: 24px;">
                  <h2 style="color: #1d4ed8;">Verifikasi Email</h2>
                  <p>Halo <b>%s</b>,</p>
                  <p>Terima kasih telah mendaftar di <b>Mitra Bengkel</b>. Untuk mengaktifkan seluruh fitur akun Anda, mohon verifikasi alamat email ini.</p>
                  <p style="margin: 24px 0;">
                    <a href="%s" style="background:#1d4ed8;color:#fff;padding:12px 20px;border-radius:6px;text-decoration:none;font-weight:600;">
                      Verifikasi Email Sekarang
                    </a>
                  </p>
                  <p>Atau salin link berikut ke browser Anda:</p>
                  <p style="word-break:break-all;color:#475569;">%s</p>
                  <p style="color:#64748b;font-size:13px;">Jika Anda tidak merasa mendaftar di Mitra Bengkel, abaikan email ini.</p>
                  <hr style="border:none;border-top:1px solid #e2e8f0;margin:24px 0;" />
                  <p style="color:#94a3b8;font-size:12px;">Tim Mitra Bengkel</p>
                </div>
                """
                .formatted(safeName, url, url);
    }
}
