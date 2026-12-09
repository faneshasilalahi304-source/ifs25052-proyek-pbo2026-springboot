package org.delcom.ifs25052proyekpbo2026springboot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DotEnvTest {

    @TempDir
    Path tempDir;

    @Test
    void loadsEnvFileAndIgnoresMissingOrInvalidLines() throws Exception {
        assertDoesNotThrow(() -> DotEnv.load(tempDir.resolve("missing.env")));

        String existingKey = "PILAHPINTAR_TEST_EXISTING";
        System.setProperty(existingKey, "original");

        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, """
                # Komentar
                
                INVALID_LINE
                =missingkey
                PATH=ignored_by_env
                PILAHPINTAR_TEST_EXISTING=overwritten
                PILAHPINTAR_TEST_DOUBLE="nilai ganda"
                PILAHPINTAR_TEST_SINGLE='nilai tunggal'
                PILAHPINTAR_TEST_SHORT=x
                PILAHPINTAR_TEST_MISMATCH="abc'
                PILAHPINTAR_TEST_MISMATCH2='abc"
                """, StandardCharsets.UTF_8);

        try {
            DotEnv.load(envFile);
            assertEquals("original", System.getProperty(existingKey));
            assertNull(System.getProperty("PATH"));
            assertEquals("nilai ganda", System.getProperty("PILAHPINTAR_TEST_DOUBLE"));
            assertEquals("nilai tunggal", System.getProperty("PILAHPINTAR_TEST_SINGLE"));
            assertEquals("x", System.getProperty("PILAHPINTAR_TEST_SHORT"));
            assertEquals("\"abc'", System.getProperty("PILAHPINTAR_TEST_MISMATCH"));
            assertEquals("'abc\"", System.getProperty("PILAHPINTAR_TEST_MISMATCH2"));
            assertNull(System.getProperty("INVALID_LINE"));
        } finally {
            System.clearProperty(existingKey);
            System.clearProperty("PILAHPINTAR_TEST_DOUBLE");
            System.clearProperty("PILAHPINTAR_TEST_SINGLE");
            System.clearProperty("PILAHPINTAR_TEST_SHORT");
            System.clearProperty("PILAHPINTAR_TEST_MISMATCH");
            System.clearProperty("PILAHPINTAR_TEST_MISMATCH2");
        }
    }

    @Test
    void defaultLoadAndDirectoryPathFailure() {
        assertDoesNotThrow(() -> DotEnv.load());
        assertThrows(UncheckedIOException.class, () -> DotEnv.load(tempDir));
    }
}
