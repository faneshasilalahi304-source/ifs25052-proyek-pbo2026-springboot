package org.delcom.ifs25052proyekpbo2026springboot.adapter.image;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

class JavaImageProcessorTest {

    private final JavaImageProcessor processor = new JavaImageProcessor();

    @Test
    void processesValidJpegResizesTo1280StripsExifAndCreatesThumbnail() throws Exception {
        byte[] largeJpeg = createJpeg(2000, 1000);
        byte[] jpegWithExif6 = injectExifOrientation(largeJpeg, 6, true);

        ProcessedImage processed = processor.process(jpegWithExif6);
        assertEquals("image/jpeg", processed.mediaType());
        // Orientasi 6 memutar 2000x1000 menjadi 1000x2000 lalu diperkecil ke sisi terpanjang 1280 -> 640x1280
        assertEquals(640, processed.width());
        assertEquals(1280, processed.height());
        assertEquals(1, JavaImageProcessor.readExifOrientation(processed.bytes()));
        assertFalse(hasApp1ExifSegment(processed.bytes()));

        ProcessedImage profile = processor.processProfile(largeJpeg);
        assertEquals(512, profile.width());
        assertEquals(256, profile.height());

        ProcessedImage thumb = processor.thumbnail(processed, 360);
        assertEquals(180, thumb.width());
        assertEquals(360, thumb.height());
    }

    @Test
    void processesPngWithAlphaOntoWhiteBackgroundWithoutUpscaling() throws Exception {
        BufferedImage rgba = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = rgba.createGraphics();
        g.setColor(new Color(0, 0, 0, 0));
        g.fillRect(0, 0, 400, 300);
        g.dispose();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(rgba, "png", out);

        ProcessedImage processed = processor.process(out.toByteArray());
        assertEquals(400, processed.width());
        assertEquals(300, processed.height());
        BufferedImage decoded = ImageIO.read(new java.io.ByteArrayInputStream(processed.bytes()));
        int rgb = decoded.getRGB(10, 10) & 0xFFFFFF;
        assertEquals(0xFFFFFF, rgb);
    }

    @Test
    void rejectsInvalidFormatsCorruptImagesAndDimensionBombs() throws Exception {
        assertThrows(ValidationException.class, () -> processor.process(null));
        assertThrows(ValidationException.class, () -> processor.process(new byte[0]));
        assertThrows(ValidationException.class, () -> processor.process("<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8)));
        assertThrows(ValidationException.class, () -> processor.process("<svg xmlns='http://www.w3.org/2000/svg'/>".getBytes(StandardCharsets.UTF_8)));
        assertThrows(ValidationException.class, () -> processor.process("GIF89a...".getBytes(StandardCharsets.US_ASCII)));
        assertThrows(ValidationException.class, () -> processor.process(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00}));

        // PNG dengan IHDR palsu untuk menguji batas dimensi bomb tanpa alokasi memori besar
        byte[] validPng = createPng(10, 10);
        assertThrows(ValidationException.class, () -> processor.process(withPngDimensions(validPng, 8001, 10)));
        assertThrows(ValidationException.class, () -> processor.process(withPngDimensions(validPng, 10, 8001)));
        assertThrows(ValidationException.class, () -> processor.process(withPngDimensions(validPng, 5001, 5001)));
        assertThrows(ValidationException.class, () -> processor.process(withPngDimensions(validPng, 0, 10)));

        JavaImageProcessor spyProc = spy(new JavaImageProcessor());
        doThrow(new IOException("write failed")).when(spyProc).encodeJpegToStream(any(), anyFloat(), any());
        assertThrows(IllegalStateException.class, () -> spyProc.process(validPng));
    }

    @Test
    void parsesAllExifEdgeCasesAndAppliesAllOrientations() throws Exception {
        byte[] baseJpeg = createJpeg(20, 10);
        assertEquals(1, JavaImageProcessor.readExifOrientation(new byte[]{(byte) 0xFF, (byte) 0xD8}));
        assertEquals(1, JavaImageProcessor.readExifOrientation(new byte[]{(byte) 0xFF, (byte) 0xD8, 0x00, 0x00, 0x00, 0x00}));
        assertEquals(1, JavaImageProcessor.readExifOrientation(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xD9, 0x00, 0x00}));
        assertEquals(3, JavaImageProcessor.readExifOrientation(injectExifOrientation(baseJpeg, 3, false)));
        assertEquals(1, JavaImageProcessor.readExifOrientation(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x01}));
        assertEquals(1, JavaImageProcessor.readExifOrientation(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x20, 0x00}));
        assertEquals(1, JavaImageProcessor.readExifOrientation(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x06, 0, 0, 0, 0}));
        assertEquals(1, JavaImageProcessor.readExifOrientation(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x12,
                'B', 'A', 'D', 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}));

        // Big-endian MM dengan tag lain sebelum 0x0112 serta nilai orientasi invalid (0 dan 9)
        assertEquals(1, JavaImageProcessor.readExifOrientation(buildCustomExifJpeg(baseJpeg, false, 0)));
        assertEquals(1, JavaImageProcessor.readExifOrientation(buildCustomExifJpeg(baseJpeg, false, 9)));

        // Segmen Exif valid tanpa tag 0x0112
        byte[] noOrientationTag = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x1A,
                'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
        assertEquals(1, JavaImageProcessor.readExifOrientation(noOrientationTag));

        // Header TIFF tidak valid
        byte[] badTiff = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x16,
                'E', 'x', 'i', 'f', 0, 0, 'I', 'X', 0, 42, 0, 0, 0, 8, 0, 0, 0, 0, 0, 0};
        assertEquals(1, JavaImageProcessor.readExifOrientation(badTiff));

        // IFD offset negatif dan di luar batas
        byte[] negativeIfdOffset = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x16,
                'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFE, 0, 0, 0, 0, 0, 0};
        assertEquals(1, JavaImageProcessor.readExifOrientation(negativeIfdOffset));
        byte[] badIfdOffset = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x16,
                'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 99, 0, 0, 0, 0, 0, 0};
        assertEquals(1, JavaImageProcessor.readExifOrientation(badIfdOffset));

        // IFD entry terpotong
        byte[] truncatedEntry = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE1, 0x00, 0x16,
                'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 8, 0, 2, 0, 0, 0, 0};
        assertEquals(1, JavaImageProcessor.readExifOrientation(truncatedEntry));

        BufferedImage sample = new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB);
        assertSame(sample, JavaImageProcessor.applyExifOrientation(sample, 1));
        assertSame(sample, JavaImageProcessor.applyExifOrientation(sample, 9));
        for (int o = 2; o <= 8; o++) {
            BufferedImage transformed = JavaImageProcessor.applyExifOrientation(sample, o);
            if (o >= 5) {
                assertEquals(10, transformed.getWidth());
                assertEquals(20, transformed.getHeight());
            } else {
                assertEquals(20, transformed.getWidth());
                assertEquals(10, transformed.getHeight());
            }
        }
    }

    private static byte[] createJpeg(int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
    }

    private static byte[] createPng(int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    private static byte[] withPngDimensions(byte[] png, int width, int height) {
        byte[] copy = png.clone();
        ByteBuffer buf = ByteBuffer.wrap(copy).order(ByteOrder.BIG_ENDIAN);
        buf.putInt(16, width);
        buf.putInt(20, height);
        return copy;
    }

    private static byte[] injectExifOrientation(byte[] jpeg, int orientation, boolean littleEndian) {
        return buildCustomExifJpeg(jpeg, littleEndian, orientation);
    }

    private static byte[] buildCustomExifJpeg(byte[] jpeg, boolean littleEndian, int orientation) {
        ByteBuffer tiff = ByteBuffer.allocate(38).order(littleEndian ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN);
        tiff.put((byte) (littleEndian ? 'I' : 'M'));
        tiff.put((byte) (littleEndian ? 'I' : 'M'));
        tiff.putShort((short) 42);
        tiff.putInt(8);
        tiff.putShort((short) 2); // 2 entries
        // Entry 1: non-orientation tag 0x0100
        tiff.putShort((short) 0x0100);
        tiff.putShort((short) 4);
        tiff.putInt(1);
        tiff.putInt(100);
        // Entry 2: orientation 0x0112
        tiff.putShort((short) 0x0112);
        tiff.putShort((short) 3);
        tiff.putInt(1);
        tiff.putShort((short) orientation);
        tiff.putShort((short) 0);

        byte[] tiffBytes = tiff.array();
        int segLen = 2 + 6 + tiffBytes.length;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg[0]);
        out.write(jpeg[1]);
        out.write(0xFF);
        out.write(0xE1);
        out.write((segLen >> 8) & 0xFF);
        out.write(segLen & 0xFF);
        out.writeBytes("Exif\0\0".getBytes(StandardCharsets.US_ASCII));
        out.writeBytes(tiffBytes);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }

    private static boolean hasApp1ExifSegment(byte[] jpeg) {
        for (int i = 2; i + 1 < jpeg.length; i++) {
            if ((jpeg[i] & 0xFF) == 0xFF && (jpeg[i + 1] & 0xFF) == 0xE1) {
                return true;
            }
        }
        return false;
    }
}
