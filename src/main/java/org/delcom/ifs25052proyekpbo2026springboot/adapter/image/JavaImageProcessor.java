package org.delcom.ifs25052proyekpbo2026springboot.adapter.image;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageProcessor;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Pemroses gambar headless berbasis {@code javax.imageio}: validasi magic bytes,
 * batas dimensi anti-bomb, perbaikan orientasi EXIF, resize bikubik, serta encode ulang JPEG tanpa EXIF.
 */
public class JavaImageProcessor implements IImageProcessor {

    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] EXIF_HEADER = {'E', 'x', 'i', 'f', 0, 0};

    private static final int MAX_SIDE_LIMIT = 8000;
    private static final long MAX_TOTAL_PIXELS = 25_000_000L;
    private static final int SCAN_MAX_SIDE = 1280;
    private static final int PROFILE_MAX_SIDE = 512;
    private static final float MAIN_QUALITY = 0.85f;
    private static final float THUMB_QUALITY = 0.80f;

    public JavaImageProcessor() {
        System.setProperty("java.awt.headless", "true");
    }

    @Override
    public ProcessedImage process(byte[] raw) {
        return processInternal(raw, SCAN_MAX_SIDE, MAIN_QUALITY);
    }

    @Override
    public ProcessedImage processProfile(byte[] raw) {
        return processInternal(raw, PROFILE_MAX_SIDE, MAIN_QUALITY);
    }

    @Override
    public ProcessedImage thumbnail(ProcessedImage image, int maxSide) {
        return processInternal(image.bytes(), maxSide, THUMB_QUALITY);
    }

    private ProcessedImage processInternal(byte[] raw, int maxSide, float quality) {
        boolean jpeg = matchesMagic(raw, JPEG_MAGIC);
        if (!jpeg && !matchesMagic(raw, PNG_MAGIC)) {
            throw new ValidationException("Format gambar tidak didukung. Gunakan JPG atau PNG.");
        }
        BufferedImage decoded = decodeSafely(raw);
        BufferedImage upright = jpeg ? applyExifOrientation(decoded, readExifOrientation(raw)) : decoded;
        return resizeAndEncodeJpeg(upright, maxSide, quality);
    }

    private BufferedImage decodeSafely(byte[] raw) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(raw))) {
            ImageReader reader = ImageIO.getImageReaders(iis).next();
            try {
                reader.setInput(iis, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > MAX_SIDE_LIMIT || height > MAX_SIDE_LIMIT
                        || (long) width * height > MAX_TOTAL_PIXELS) {
                    throw new ValidationException("Foto tidak bisa dibaca. Coba ambil ulang.");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (ValidationException ve) {
            throw ve;
        } catch (IOException | RuntimeException e) {
            throw new ValidationException("Foto tidak bisa dibaca. Coba ambil ulang.");
        }
    }

    private ProcessedImage resizeAndEncodeJpeg(BufferedImage source, int maxSide, float quality) {
        int srcW = source.getWidth();
        int srcH = source.getHeight();
        double scale = Math.min(1.0, (double) maxSide / Math.max(srcW, srcH));
        int targetW = Math.max(1, (int) Math.round(srcW * scale));
        int targetH = Math.max(1, (int) Math.round(srcH * scale));

        BufferedImage output = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = output.createGraphics();
        try {
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, targetW, targetH);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source, 0, 0, targetW, targetH, null);
        } finally {
            g.dispose();
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
            encodeJpegToStream(output, quality, ios);
            return new ProcessedImage(out.toByteArray(), "image/jpeg", targetW, targetH);
        } catch (IOException e) {
            throw new IllegalStateException("Gagal mengenkode gambar JPEG", e);
        }
    }

    void encodeJpegToStream(BufferedImage image, float quality, ImageOutputStream ios) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), param);
            ios.flush();
        } finally {
            writer.dispose();
        }
    }

    static boolean matchesMagic(byte[] raw, byte[] magic) {
        return raw != null && raw.length >= magic.length
                && Arrays.equals(raw, 0, magic.length, magic, 0, magic.length);
    }

    static int readExifOrientation(byte[] jpeg) {
        int pos = 2;
        while (pos + 4 <= jpeg.length && (jpeg[pos] & 0xFF) == 0xFF) {
            int marker = jpeg[pos + 1] & 0xFF;
            if (marker == 0xDA || marker == 0xD9) {
                break;
            }
            int segmentLen = u16(jpeg, pos + 2, false);
            if (segmentLen < 2 || pos + 2 + segmentLen > jpeg.length) {
                break;
            }
            if (marker == 0xE1 && segmentLen >= 16
                    && Arrays.equals(jpeg, pos + 4, pos + 10, EXIF_HEADER, 0, EXIF_HEADER.length)) {
                return parseTiffOrientation(jpeg, pos + 10, pos + 2 + segmentLen);
            }
            pos += 2 + segmentLen;
        }
        return 1;
    }

    private static int parseTiffOrientation(byte[] data, int tiffStart, int limit) {
        String byteOrder = new String(data, tiffStart, 2, StandardCharsets.US_ASCII);
        if (!"II".equals(byteOrder) && !"MM".equals(byteOrder)) {
            return 1;
        }
        boolean littleEndian = "II".equals(byteOrder);
        int ifdOffset = readInt(data, tiffStart + 4, littleEndian);
        int ifdPos = tiffStart + ifdOffset;
        if (ifdPos < tiffStart || ifdPos + 2 > limit) {
            return 1;
        }
        int count = u16(data, ifdPos, littleEndian);
        for (int i = 0; i < count; i++) {
            int entry = ifdPos + 2 + i * 12;
            if (entry + 12 > limit) {
                break;
            }
            int tag = u16(data, entry, littleEndian);
            if (tag == 0x0112) {
                int val = u16(data, entry + 8, littleEndian);
                return (val >= 1 && val <= 8) ? val : 1;
            }
        }
        return 1;
    }

    private static int u16(byte[] data, int offset, boolean littleEndian) {
        int b0 = data[offset] & 0xFF;
        int b1 = data[offset + 1] & 0xFF;
        return littleEndian ? (b0 | (b1 << 8)) : ((b0 << 8) | b1);
    }

    private static int readInt(byte[] data, int offset, boolean littleEndian) {
        int b0 = data[offset] & 0xFF;
        int b1 = data[offset + 1] & 0xFF;
        int b2 = data[offset + 2] & 0xFF;
        int b3 = data[offset + 3] & 0xFF;
        return littleEndian
                ? (b0 | (b1 << 8) | (b2 << 16) | (b3 << 24))
                : ((b0 << 24) | (b1 << 16) | (b2 << 8) | b3);
    }

    static BufferedImage applyExifOrientation(BufferedImage img, int orientation) {
        if (orientation == 1) {
            return img;
        }
        int w = img.getWidth();
        int h = img.getHeight();
        AffineTransform tx = new AffineTransform();
        int newW = w;
        int newH = h;
        switch (orientation) {
            case 2 -> {
                tx.scale(-1.0, 1.0);
                tx.translate(-w, 0);
            }
            case 3 -> {
                tx.translate(w, h);
                tx.rotate(Math.PI);
            }
            case 4 -> {
                tx.scale(1.0, -1.0);
                tx.translate(0, -h);
            }
            case 5 -> {
                tx.rotate(-Math.PI / 2);
                tx.scale(-1.0, 1.0);
                newW = h;
                newH = w;
            }
            case 6 -> {
                tx.translate(h, 0);
                tx.rotate(Math.PI / 2);
                newW = h;
                newH = w;
            }
            case 7 -> {
                tx.scale(-1.0, 1.0);
                tx.translate(-h, 0);
                tx.translate(0, w);
                tx.rotate(3 * Math.PI / 2);
                newW = h;
                newH = w;
            }
            case 8 -> {
                tx.translate(0, w);
                tx.rotate(3 * Math.PI / 2);
                newW = h;
                newH = w;
            }
            default -> {
                return img;
            }
        }
        AffineTransformOp op = new AffineTransformOp(tx, AffineTransformOp.TYPE_BILINEAR);
        BufferedImage rotated = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_ARGB);
        op.filter(img, rotated);
        return rotated;
    }
}
