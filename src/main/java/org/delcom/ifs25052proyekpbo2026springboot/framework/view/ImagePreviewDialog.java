package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;

/**
 * Dialog pratinjau gambar sederhana dengan fokus kembali aman saat ditutup.
 */
public final class ImagePreviewDialog {

    private ImagePreviewDialog() {
    }

    public static void open(String imageUrl, String title) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title == null || title.isBlank() ? "Pratinjau Gambar" : title);
        dialog.setWidth("min(92vw, 720px)");
        dialog.setCloseOnEsc(true);

        Image image = new Image(imageUrl, title == null || title.isBlank() ? "Foto sampah" : title);
        image.addClassName("pp-preview-img");
        image.setWidthFull();
        image.getElement().setAttribute("decoding", "async");

        Button closeBtn = new Button("Tutup", e -> dialog.close());
        closeBtn.addClassName("pp-touch-btn");
        closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(image);
        dialog.getFooter().add(closeBtn);
        dialog.open();
    }
}
