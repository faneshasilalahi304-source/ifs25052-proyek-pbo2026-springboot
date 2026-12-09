package org.delcom.ifs25052proyekpbo2026springboot.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Utilitas hashing kata sandi menggunakan SHA-256 bersalt acak 16 byte
 * dengan format {@code sha256$<saltHex>$<hashHex>}.
 */
public final class PasswordHasher {

    private static final String PREFIX = "sha256";
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HexFormat HEX = HexFormat.of();

    private PasswordHasher() {
    }

    public static String hash(String rawPassword) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] digest = digestWithSalt(rawPassword, salt);
        return PREFIX + "$" + HEX.formatHex(salt) + "$" + HEX.formatHex(digest);
    }

    public static boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) {
            return false;
        }
        String[] parts = storedHash.split("\\$");
        if (parts.length != 3 || !PREFIX.equals(parts[0])) {
            return false;
        }
        try {
            byte[] salt = HEX.parseHex(parts[1]);
            byte[] expected = HEX.parseHex(parts[2]);
            byte[] actual = digestWithSalt(rawPassword, salt);
            return MessageDigest.isEqual(expected, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] digestWithSalt(String rawPassword, byte[] salt) {
        MessageDigest md = messageDigest("SHA-256");
        md.update(salt);
        return md.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
    }

    static MessageDigest messageDigest(String algorithm) {
        try {
            return MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritma hash tidak tersedia", e);
        }
    }
}
