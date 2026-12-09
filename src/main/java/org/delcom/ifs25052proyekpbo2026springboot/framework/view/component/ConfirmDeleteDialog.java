package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Paragraph;

/**
 * Dialog konfirmasi hapus dengan tombol destruktif di paling kanan footer.
 */
public final class ConfirmDeleteDialog {

    private ConfirmDeleteDialog() {
    }

    public static void open(String title, String message, String confirmLabel, Runnable onConfirm) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(title);
        dialog.setCloseOnEsc(true);
        dialog.setWidth("min(92vw, 440px)");

        Paragraph text = new Paragraph(message);
        text.addClassName("pp-muted");
        dialog.add(text);

        Button cancelBtn = new Button("Batal", e -> dialog.close());
        cancelBtn.addClassName("pp-touch-btn");

        Button deleteBtn = new Button(confirmLabel, e -> {
            dialog.close();
            onConfirm.run();
        });
        deleteBtn.addClassName("pp-touch-btn");
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);

        dialog.getFooter().add(cancelBtn, deleteBtn);
        dialog.open();
    }
}
