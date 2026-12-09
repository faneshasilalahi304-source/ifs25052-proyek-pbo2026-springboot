package org.delcom.ifs25052proyekpbo2026springboot.adapter.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.OptionalInt;

/**
 * Penandatangan dan verifikator token cookie sesi menggunakan HMAC-SHA256
 * dengan perbandingan constant-time. Format: {@code v1.<uid>.<expEpoch>.<sig>}.
 */
public class TokenSigner {

    private static final String VERSION = "v1";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;

    public TokenSigner(byte[] secret) {
        if (secret == null || secret.length < 32) {
            throw new IllegalArgumentException("Secret cookie minimal 32 byte.");
        }
        this.secret = secret.clone();
    }

    public String sign(int userId, Instant expiresAt) {
        String payload = VERSION + "." + userId + "." + expiresAt.getEpochSecond();
        byte[] sig = hmacSha256(payload, HMAC_ALGORITHM);
        return payload + "." + ENCODER.encodeToString(sig);
    }

    public OptionalInt verify(String token, Instant now) {
        if (token == null || token.isBlank()) {
            return OptionalInt.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 4 || !VERSION.equals(parts[0])) {
            return OptionalInt.empty();
        }
        try {
            int userId = Integer.parseInt(parts[1]);
            long expEpoch = Long.parseLong(parts[2]);
            if (expEpoch <= now.getEpochSecond()) {
                return OptionalInt.empty();
            }
            byte[] providedSig = DECODER.decode(parts[3]);
            String payload = parts[0] + "." + parts[1] + "." + parts[2];
            byte[] expectedSig = hmacSha256(payload, HMAC_ALGORITHM);
            if (!MessageDigest.isEqual(expectedSig, providedSig)) {
                return OptionalInt.empty();
            }
            return OptionalInt.of(userId);
        } catch (IllegalArgumentException e) {
            return OptionalInt.empty();
        }
    }

    byte[] hmacSha256(String payload, String algorithm) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret, algorithm));
            return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Gagal menghitung tanda tangan token", e);
        }
    }
}
