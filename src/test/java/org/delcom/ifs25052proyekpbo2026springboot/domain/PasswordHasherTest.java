package org.delcom.ifs25052proyekpbo2026springboot.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void hashesWithUniqueSaltAndVerifiesMatches() {
        String hash1 = PasswordHasher.hash("rahasia123");
        String hash2 = PasswordHasher.hash("rahasia123");

        assertNotEquals(hash1, hash2);
        assertTrue(hash1.startsWith("sha256$"));
        assertTrue(PasswordHasher.matches("rahasia123", hash1));
        assertTrue(PasswordHasher.matches("rahasia123", hash2));
        assertFalse(PasswordHasher.matches("salah", hash1));
    }

    @Test
    void rejectsMalformedTamperedOrNullInputs() {
        String valid = PasswordHasher.hash("abcd");
        String tampered = valid.substring(0, valid.length() - 2) + (valid.endsWith("00") ? "ff" : "00");

        assertFalse(PasswordHasher.matches(null, valid));
        assertFalse(PasswordHasher.matches("abcd", null));
        assertFalse(PasswordHasher.matches("abcd", "invalid"));
        assertFalse(PasswordHasher.matches("abcd", "md5$00$00"));
        assertFalse(PasswordHasher.matches("abcd", "sha256$not-hex$00"));
        assertFalse(PasswordHasher.matches("abcd", tampered));
    }

    @Test
    void throwsIllegalStateWhenAlgorithmUnavailable() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> PasswordHasher.messageDigest("ALGO-TIDAK-ADA"));
        assertEquals("Algoritma hash tidak tersedia", ex.getMessage());
    }
}
