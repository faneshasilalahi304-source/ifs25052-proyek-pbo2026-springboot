package org.delcom.ifs25052proyekpbo2026springboot.adapter.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenSignerTest {

    private static final byte[] SECRET = "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8);
    private static final byte[] OTHER_SECRET = "abcdef0123456789abcdef0123456789".getBytes(StandardCharsets.UTF_8);

    @Test
    void signsAndVerifiesValidTokenAndRejectsTamperedOrExpired() {
        TokenSigner signer = new TokenSigner(SECRET);
        Instant now = Instant.ofEpochSecond(1_700_000_000L);
        String token = signer.sign(42, now.plusSeconds(3600));

        OptionalInt verified = signer.verify(token, now);
        assertTrue(verified.isPresent());
        assertEquals(42, verified.getAsInt());

        // Kedaluwarsa
        assertTrue(signer.verify(token, now.plusSeconds(3600)).isEmpty());

        // Dimodifikasi
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");
        assertTrue(signer.verify(tampered, now).isEmpty());

        // Secret berbeda
        assertTrue(new TokenSigner(OTHER_SECRET).verify(token, now).isEmpty());

        // Bentuk salah / null / versi salah / non-numeric / base64 invalid
        assertTrue(signer.verify(null, now).isEmpty());
        assertTrue(signer.verify(" ", now).isEmpty());
        assertTrue(signer.verify("v1.1.2", now).isEmpty());
        assertTrue(signer.verify("v2.1.1800000000.sig", now).isEmpty());
        assertTrue(signer.verify("v1.abc.1800000000.sig", now).isEmpty());
        assertTrue(signer.verify("v1.1.1800000000.!!!", now).isEmpty());
    }

    @Test
    void validatesSecretLengthAndAlgorithmErrors() {
        assertThrows(IllegalArgumentException.class, () -> new TokenSigner(null));
        assertThrows(IllegalArgumentException.class, () -> new TokenSigner(new byte[31]));

        TokenSigner signer = new TokenSigner(SECRET);
        assertThrows(IllegalStateException.class, () -> signer.hmacSha256("p", "ALGO-TIDAK-ADA"));
    }
}
