package org.delcom.ifs25052proyekpbo2026springboot.adapter.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void storesResolvesAndDeletesMainAndThumbnailFiles() throws Exception {
        FileStorage storage = new FileStorage(tempDir.toString());
        assertEqualsBase(tempDir.toAbsolutePath().normalize(), storage.getBaseDir());

        String rel = storage.store("scans", new byte[]{1, 2}, new byte[]{3, 4});
        assertTrue(rel.startsWith("scans/"));
        assertTrue(rel.endsWith(".jpg"));
        Path mainPath = storage.resolve(rel);
        Path thumbPath = storage.resolve(rel.replace(".jpg", "_t.jpg"));
        assertArrayEquals(new byte[]{1, 2}, Files.readAllBytes(mainPath));
        assertArrayEquals(new byte[]{3, 4}, Files.readAllBytes(thumbPath));

        storage.delete(rel);
        assertFalse(Files.exists(mainPath));
        assertFalse(Files.exists(thumbPath));

        // Menghapus file yang sudah tidak ada tidak gagal
        assertDoesNotThrow(() -> storage.delete(rel));
        assertDoesNotThrow(() -> storage.delete(null));
        assertDoesNotThrow(() -> storage.delete("   "));

        String profileRel = storage.storeSingle("profiles", new byte[]{5, 6});
        assertTrue(Files.exists(storage.resolve(profileRel)));
        storage.delete("profiles/bukan-jpg.bin");
    }

    @Test
    void rejectsPathTraversalAndHandlesIoFailures() throws Exception {
        FileStorage storage = new FileStorage(tempDir.toString());

        assertThrows(IllegalArgumentException.class, () -> storage.resolve(null));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("  "));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("../escape.jpg"));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("."));

        Path blockingFile = tempDir.resolve("notadir");
        Files.writeString(blockingFile, "x");
        assertThrows(UncheckedIOException.class, () -> new FileStorage(blockingFile.toString()));
        assertThrows(UncheckedIOException.class, () -> storage.storeSingle("notadir", new byte[]{1}));

        Path nonEmptyDir = tempDir.resolve("scans").resolve("dir.jpg");
        Files.createDirectories(nonEmptyDir);
        Files.writeString(nonEmptyDir.resolve("inside.txt"), "keep");
        assertThrows(UncheckedIOException.class, () -> storage.delete("scans/dir.jpg"));
    }

    private static void assertEqualsBase(Path expected, Path actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }
}
