package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.UploadHandler;

import java.util.function.BiConsumer;

/**
 * Zona unggah foto sampah yang aksesibel (kamera atau galeri, drag-and-drop, keyboard).
 */
public class UploadZone extends Div {

    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private final Upload upload;

    public UploadZone(
            String uploadId,
            BiConsumer<String, byte[]> onFileLoaded,
            Runnable onPrivacyClick,
            Runnable onInvalidFile
    ) {
        addClassName("pp-upload-zone");

        Span title = new Span("Unggah Foto Sampah (JPG atau PNG, maks. 8 MB)");
        title.addClassName("pp-h3");

        upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            String mime = metadata != null ? metadata.contentType() : null;
            onFileLoaded.accept(mime, bytes);
        }));
        upload.setId(uploadId);
        upload.setAcceptedFileTypes("image/jpeg", "image/png", ".jpg", ".jpeg", ".png");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(MAX_BYTES);

        Button pickBtn = new Button("Ambil foto atau pilih dari galeri");
        pickBtn.addClassName("pp-touch-btn");
        pickBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        upload.setUploadButton(pickBtn);
        upload.setDropLabel(new Span("Atau seret foto ke area ini"));

        upload.addFileRejectedListener(e -> {
            if (onInvalidFile != null) {
                onInvalidFile.run();
            }
        });

        Paragraph tips = new Paragraph("Tips: foto satu benda di tempat terang, arahkan kamera agak dekat.");
        tips.addClassName("pp-small");

        Div privacyRow = new Div();
        privacyRow.addClassName("pp-row-wrap");
        Span privacyNote = new Span("Foto diperkecil dan metadata lokasi (EXIF) dihapus otomatis sebelum dikirim.");
        privacyNote.addClassName("pp-small");
        Button privacyBtn = new Button("Lihat data yang dikirim ke AI", e -> {
            if (onPrivacyClick != null) {
                onPrivacyClick.run();
            }
        });
        privacyBtn.addClassName("pp-touch-btn");
        privacyBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        privacyRow.add(privacyNote, privacyBtn);

        add(title, upload, tips, privacyRow);
    }

    public void clearFileList() {
        upload.clearFileList();
    }
}
