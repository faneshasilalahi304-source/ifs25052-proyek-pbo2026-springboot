package org.delcom.ifs25052proyekpbo2026springboot.adapter.storage;

import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageStore;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Penyimpanan berkas gambar lokal berbasis JPEG dengan nama UUID dan proteksi path traversal.
 */
public class FileStorage implements IImageStore {

    private final Path baseDir;

    public FileStorage(String uploadDir) {
        this.baseDir = Path.of(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.baseDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal membuat direktori unggahan", e);
        }
    }

    public Path getBaseDir() {
        return baseDir;
    }

    @Override
    public String store(String subDir, byte[] jpegBytes, byte[] thumbnailBytes) {
        String id = UUID.randomUUID().toString();
        String mainRel = subDir + "/" + id + ".jpg";
        String thumbRel = subDir + "/" + id + "_t.jpg";
        writeBytes(mainRel, jpegBytes);
        writeBytes(thumbRel, thumbnailBytes);
        return mainRel;
    }

    @Override
    public String storeSingle(String subDir, byte[] jpegBytes) {
        String mainRel = subDir + "/" + UUID.randomUUID() + ".jpg";
        writeBytes(mainRel, jpegBytes);
        return mainRel;
    }

    @Override
    public void delete(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(relativePath));
            if (relativePath.endsWith(".jpg")) {
                String thumbRel = relativePath.substring(0, relativePath.length() - 4) + "_t.jpg";
                Files.deleteIfExists(resolve(thumbRel));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menghapus berkas gambar", e);
        }
    }

    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Path gambar tidak boleh kosong.");
        }
        Path target = baseDir.resolve(relativePath).normalize();
        if (!target.startsWith(baseDir) || target.equals(baseDir)) {
            throw new IllegalArgumentException("Path gambar tidak valid.");
        }
        return target;
    }

    private void writeBytes(String relativePath, byte[] bytes) {
        Path target = resolve(relativePath);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException("Gagal menyimpan berkas gambar", e);
        }
    }
}
