package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.UserUseCase;

/**
 * Halaman profil pengguna ({@code /profile}) untuk ubah nama, kata sandi, dan foto profil.
 */
@Route(value = "profile", layout = MainLayout.class)
@PageTitle("Profil - PilahPintar")
public class ProfileView extends Div implements BeforeLeaveObserver {

    private static final String DEFAULT_AVATAR = "data:image/svg+xml;utf8,"
            + "<svg xmlns='http://www.w3.org/2000/svg' width='72' height='72' viewBox='0 0 72 72'>"
            + "<rect width='72' height='72' rx='36' fill='%23F0FDFA'/>"
            + "<circle cx='36' cy='28' r='12' fill='%230F766E'/>"
            + "<path d='M16 60c4-11 14-16 20-16s16 5 20 16' fill='%230F766E'/></svg>";

    private boolean dirty = false;

    public ProfileView(UserUseCase userUseCase) {
        ViewHelpers.configureMainRegion(this, "Profil Pengguna");
        addClassNames("pp-page", "pp-page-narrow");

        User current = AuthSession.getUser().orElse(null);
        add(new PageHeader("Profil Pengguna", "Kelola informasi akun dan foto profilmu."));
        if (current == null) {
            return;
        }

        Div card = PageCard.create();

        Image photo = new Image();
        photo.addClassName("pp-avatar-lg");
        photo.getElement().setAttribute("width", "72");
        photo.getElement().setAttribute("height", "72");
        photo.getElement().setAttribute("decoding", "async");
        refreshPhoto(photo, current.getPhotoPath());

        photo.addClickListener(e -> {
            User latest = AuthSession.getUser().orElse(current);
            if (latest.getPhotoPath() != null && !latest.getPhotoPath().isBlank()) {
                ImagePreviewDialog.open("/uploads/" + latest.getPhotoPath(), latest.getFullName());
            }
        });

        Upload upload = new Upload(UploadHandler.inMemory((metadata, bytes) -> {
            try {
                User updated = userUseCase.updatePhoto(current.getId(), bytes);
                AuthSession.login(updated);
                refreshPhoto(photo, updated.getPhotoPath());
                ViewHelpers.showSuccess("Foto profil berhasil diperbarui.");
            } catch (DomainException e) {
                ViewHelpers.showError(e.getMessage());
            }
        }));
        upload.setAcceptedFileTypes("image/jpeg", "image/png", ".jpg", ".jpeg", ".png");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(8 * 1024 * 1024);
        Button uploadBtn = new Button("Unggah Foto Profil");
        uploadBtn.addClassName("pp-touch-btn");
        upload.setUploadButton(uploadBtn);

        Div photoRow = new Div(photo, upload);
        photoRow.addClassName("pp-row-wrap");

        Span meta = new Span("Username: " + current.getUsername() + " | Peran: " + current.getRole().name());
        meta.addClassName("pp-small");

        TextField fullNameField = new TextField("Nama Lengkap");
        fullNameField.setValue(current.getFullName());
        fullNameField.setWidthFull();
        fullNameField.setRequiredIndicatorVisible(true);

        H2 pwTitle = new H2("Ganti Kata Sandi (Opsional)");
        pwTitle.addClassName("pp-h2");

        PasswordField currentPwField = new PasswordField("Kata Sandi Lama (wajib jika mengganti sandi)");
        currentPwField.setWidthFull();
        currentPwField.setRevealButtonVisible(true);

        PasswordField newPwField = new PasswordField("Kata Sandi Baru (min. 4 karakter)");
        newPwField.setWidthFull();
        newPwField.setRevealButtonVisible(true);

        fullNameField.addValueChangeListener(e -> dirty = !fullNameField.getValue().equals(current.getFullName())
                || !currentPwField.isEmpty() || !newPwField.isEmpty());
        currentPwField.addValueChangeListener(e -> dirty = !fullNameField.getValue().equals(current.getFullName())
                || !currentPwField.isEmpty() || !newPwField.isEmpty());
        newPwField.addValueChangeListener(e -> dirty = !fullNameField.getValue().equals(current.getFullName())
                || !currentPwField.isEmpty() || !newPwField.isEmpty());

        Div errorBox = new Div();
        errorBox.addClassName("pp-inline-error");
        errorBox.getElement().setAttribute("role", "alert");
        errorBox.setVisible(false);

        Button saveBtn = new Button("Simpan Profil");
        saveBtn.addClassName("pp-touch-btn");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveBtn.setDisableOnClick(true);
        saveBtn.addClickListener(event -> {
            errorBox.setVisible(false);
            try {
                User updated = userUseCase.updateProfile(
                        current.getId(),
                        fullNameField.getValue(),
                        currentPwField.getValue(),
                        newPwField.getValue()
                );
                AuthSession.login(updated);
                currentPwField.clear();
                newPwField.clear();
                dirty = false;
                ViewHelpers.showSuccess("Profil berhasil disimpan.");
            } catch (DomainException e) {
                errorBox.setText(e.getMessage());
                errorBox.setVisible(true);
                ViewHelpers.showError(e.getMessage());
            } finally {
                saveBtn.setEnabled(true);
            }
        });

        Div actions = new Div(saveBtn);
        actions.addClassName("pp-dialog-actions");

        card.add(photoRow, meta, errorBox, fullNameField, pwTitle, currentPwField, newPwField, actions);
        add(card);
    }

    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (!dirty) {
            return;
        }
        BeforeLeaveEvent.ContinueNavigationAction action = event.postpone();
        Dialog confirm = new Dialog();
        confirm.setHeaderTitle("Perubahan Belum Disimpan");
        confirm.setWidth("min(92vw, 420px)");
        Paragraph msg = new Paragraph("Ada perubahan profil yang belum disimpan. Tetap tinggalkan halaman ini?");
        msg.addClassName("pp-muted");
        confirm.add(msg);

        Button stayBtn = new Button("Tetap di Sini", e -> confirm.close());
        stayBtn.addClassName("pp-touch-btn");
        Button leaveBtn = new Button("Tinggalkan", e -> {
            dirty = false;
            confirm.close();
            action.proceed();
        });
        leaveBtn.addClassName("pp-touch-btn");
        leaveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.getFooter().add(stayBtn, leaveBtn);
        confirm.open();
    }

    private static void refreshPhoto(Image photo, String photoPath) {
        if (photoPath != null && !photoPath.isBlank()) {
            photo.setSrc("/uploads/" + photoPath);
            photo.setAlt("Foto profil pengguna");
            photo.addClassName("pp-clickable");
        } else {
            photo.setSrc(DEFAULT_AVATAR);
            photo.setAlt("Avatar default pengguna");
            photo.removeClassName("pp-clickable");
        }
    }
}
