package org.delcom.ifs25052proyekpbo2026springboot.domain.port;

public interface IImageStore {

    String store(String subDir, byte[] jpegBytes, byte[] thumbnailBytes);

    String storeSingle(String subDir, byte[] jpegBytes);

    void delete(String relativePath);
}
