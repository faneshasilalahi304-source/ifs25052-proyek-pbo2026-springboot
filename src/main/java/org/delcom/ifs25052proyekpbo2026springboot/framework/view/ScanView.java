package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.UIDetachedException;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.QuotaExceededException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanOutcome;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.ResultCard;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.UploadZone;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;
import org.springframework.beans.factory.annotation.Value;

import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Halaman pemindaian sampah ({@code /scan}): unggah foto (async + @Push),
 * pencarian teks kamus/AI, dan wizard pemilihan manual.
 */
@Route(value = "scan", layout = MainLayout.class)
@PageTitle("Pindai Sampah - PilahPintar")
public class ScanView extends Div {

    private final ScanUseCase scanUseCase;
    private final DictionaryUseCase dictionaryUseCase;
    private final IImageProcessor imageProcessor;
    private final ScanPresenter presenter;
    private final int dailyLimit;

    private final Div photoTabPanel = new Div();
    private final Div textTabPanel = new Div();
    private final Div idlePanel = new Div();
    private final Div previewPanel = new Div();
    private final Div loadingPanel = new Div();
    private final Div fallbackPanel = new Div();
    private final Div manualWizardPanel = new Div();
    private final Div resultPanel = new Div();

    private final Span quotaBadge = new Span();
    private final Image previewImage = new Image();
    private final Checkbox savePhotoCheckbox = new Checkbox("Simpan foto di riwayat");
    private final Paragraph loadingStatus = new Paragraph("Memeriksa foto... biasanya kurang dari 8 detik.");
    private final TextField textInput = new TextField("Ketik nama benda sampah");
    private final Div suggestionsBox = new Div();
    private final TextField manualLabelField = new TextField("Nama benda sampah");

    private UploadZone uploadZone;
    private Button photoTabBtn;
    private Button textTabBtn;
    private byte[] pendingImageBytes;
    private AtomicBoolean activeCancelled;
    private int currentUserId;

    public ScanView(
            ScanUseCase scanUseCase,
            DictionaryUseCase dictionaryUseCase,
            IImageProcessor imageProcessor,
            ScanPresenter presenter,
            @Value("${app.ai.daily-limit:20}") int dailyLimit
    ) {
        this.scanUseCase = scanUseCase;
        this.dictionaryUseCase = dictionaryUseCase;
        this.imageProcessor = imageProcessor;
        this.presenter = presenter;
        this.dailyLimit = dailyLimit;

        ViewHelpers.configureMainRegion(this, "Pindai Sampah");
        addClassNames("pp-page", "pp-page-narrow");

        User user = AuthSession.getUser().orElse(null);
        add(new PageHeader("Pindai Sampah", "Unggah foto atau ketik nama benda untuk mengetahui cara pemilahan yang benar."));
        if (user == null) {
            return;
        }
        this.currentUserId = user.getId();

        quotaBadge.addClassName("pp-pill");
        refreshQuotaBadge();
        add(quotaBadge);

        Div tabBar = new Div();
        tabBar.addClassName("pp-chip-row");
        tabBar.getElement().setAttribute("role", "tablist");
        tabBar.getElement().setAttribute("aria-label", "Metode pindai sampah");

        photoTabBtn = new Button("Foto", e -> selectTab(true));
        photoTabBtn.getElement().setAttribute("role", "tab");
        photoTabBtn.getElement().setAttribute("aria-selected", "true");
        photoTabBtn.addClassNames("pp-chip", "pp-chip--active");

        textTabBtn = new Button("Ketik nama benda", e -> selectTab(false));
        textTabBtn.getElement().setAttribute("role", "tab");
        textTabBtn.getElement().setAttribute("aria-selected", "false");
        textTabBtn.addClassName("pp-chip");

        tabBar.add(photoTabBtn, textTabBtn);
        add(tabBar);

        buildPhotoTab();
        buildTextTab();
        buildManualWizard();

        resultPanel.setId("scan-result");
        resultPanel.getElement().setAttribute("aria-live", "polite");
        resultPanel.setVisible(false);

        fallbackPanel.setVisible(false);
        manualWizardPanel.setVisible(false);

        add(photoTabPanel, textTabPanel, fallbackPanel, manualWizardPanel, resultPanel);
        textTabPanel.setVisible(false);
    }

    private void buildPhotoTab() {
        photoTabPanel.addClassName("pp-card");

        uploadZone = new UploadZone(
                "scan-upload",
                (mime, bytes) -> onImageSelected(bytes),
                this::openPrivacyDialog,
                () -> ViewHelpers.showError("Ukuran atau format foto tidak valid. Gunakan JPG atau PNG maksimal 8 MB.")
        );

        Div idleAltRow = new Div();
        idleAltRow.addClassName("pp-row-wrap");
        Button switchTextBtn = new Button("Cari lewat teks atau kamus", e -> selectTab(false));
        switchTextBtn.addClassName("pp-touch-btn");
        Button openManualBtn = new Button("Pilih manual (3 pertanyaan)", e -> showManualWizard(""));
        openManualBtn.addClassName("pp-touch-btn");
        idleAltRow.add(switchTextBtn, openManualBtn);

        idlePanel.add(uploadZone, idleAltRow);
        uploadZone.setWidthFull();

        previewImage.addClassName("pp-preview-img");
        previewImage.getElement().setAttribute("width", "320");
        previewImage.getElement().setAttribute("height", "240");
        previewImage.setAlt("Pratinjau foto sampah yang akan dipindai");

        savePhotoCheckbox.setId("scan-save-photo");
        savePhotoCheckbox.setValue(true);

        Button changePhotoBtn = new Button("Ganti foto", e -> resetToIdle());
        changePhotoBtn.addClassName("pp-touch-btn");

        Button scanSubmitBtn = new Button("Kenali sampah", e -> submitPhotoScan());
        scanSubmitBtn.setId("scan-submit");
        scanSubmitBtn.addClassName("pp-primary-btn");
        scanSubmitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div previewActions = new Div(changePhotoBtn, scanSubmitBtn);
        previewActions.addClassName("pp-row-wrap");

        previewPanel.addClassName("pp-card");
        previewPanel.add(previewImage, savePhotoCheckbox, previewActions);
        previewPanel.setVisible(false);

        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        loadingStatus.addClassName("pp-muted");

        Div skeleton = new Div();
        skeleton.addClassName("pp-skeleton");
        Div sk1 = new Div();
        sk1.addClassNames("pp-skeleton-bar", "pp-skeleton-bar--wide");
        Div sk2 = new Div();
        sk2.addClassNames("pp-skeleton-bar", "pp-skeleton-bar--mid");
        Div sk3 = new Div();
        sk3.addClassNames("pp-skeleton-bar", "pp-skeleton-bar--full");
        skeleton.add(sk1, sk2, sk3);

        Button cancelBtn = new Button("Batal", e -> cancelAsyncScan());
        cancelBtn.addClassName("pp-touch-btn");

        loadingPanel.addClassName("pp-card");
        loadingPanel.getElement().setAttribute("aria-live", "polite");
        loadingPanel.add(progress, loadingStatus, skeleton, cancelBtn);
        loadingPanel.setVisible(false);

        photoTabPanel.add(idlePanel, previewPanel, loadingPanel);
    }

    private void buildTextTab() {
        textTabPanel.addClassName("pp-card");

        textInput.setWidthFull();
        textInput.setPlaceholder("Contoh: botol plastik, baterai bekas, bungkus kopi sachet");
        textInput.setValueChangeMode(ValueChangeMode.LAZY);
        textInput.setValueChangeTimeout(300);
        ViewHelpers.setInnerInputId(textInput, "scan-text", "Nama benda sampah");

        suggestionsBox.addClassName("pp-chip-row");
        suggestionsBox.setVisible(false);
        textInput.addValueChangeListener(ev -> updateSuggestions(ev.getValue()));

        Button textSubmitBtn = new Button("Kenali benda", e -> submitTextScan(textInput.getValue()));
        textSubmitBtn.setId("scan-text-submit");
        textSubmitBtn.addClassName("pp-primary-btn");
        textSubmitBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        textInput.addKeyPressListener(Key.ENTER, e -> submitTextScan(textInput.getValue()));

        textTabPanel.add(textInput, suggestionsBox, textSubmitBtn);
    }

    private void buildManualWizard() {
        manualWizardPanel.addClassName("pp-card");

        H2 wizardHeading = new H2("Panduan Pilih Manual (3 Pertanyaan)");
        wizardHeading.addClassName("pp-h2");

        RadioButtonGroup<String> q1Organic = new RadioButtonGroup<>("1. Apakah berasal dari makhluk hidup (sisa makanan atau daun)?");
        q1Organic.setItems("Ya", "Tidak");
        q1Organic.setValue("Tidak");

        RadioButtonGroup<String> q2Hazardous = new RadioButtonGroup<>("2. Apakah berbahaya, beracun, atau elektronik (baterai, lampu, obat, kimia)?");
        q2Hazardous.setItems("Ya", "Tidak");
        q2Hazardous.setValue("Tidak");

        Select<WasteSubCategory> q3Material = new Select<>();
        q3Material.setLabel("3. Pilih jenis bahan terdekat");
        q3Material.setItems(WasteSubCategory.values());
        q3Material.setItemLabelGenerator(sub -> sub.parent().getLabel() + " - " + sub.getLabel());
        q3Material.setValue(WasteSubCategory.PLASTIK);
        q3Material.setWidthFull();

        q1Organic.addValueChangeListener(e -> {
            if ("Ya".equals(e.getValue())) {
                q2Hazardous.setValue("Tidak");
                q3Material.setValue(WasteSubCategory.SISA_MAKANAN);
            }
        });
        q2Hazardous.addValueChangeListener(e -> {
            if ("Ya".equals(e.getValue())) {
                q1Organic.setValue("Tidak");
                q3Material.setValue(WasteSubCategory.BATERAI);
            }
        });

        manualLabelField.setWidthFull();
        manualLabelField.setPlaceholder("Contoh: Bungkus kopi sachet");
        manualLabelField.setRequiredIndicatorVisible(true);

        Button saveManualBtn = new Button("Simpan Pilihan Manual", e -> {
            WasteSubCategory chosenSub = q3Material.getValue();
            WasteCategory chosenCat = chosenSub != null ? chosenSub.parent() : WasteCategory.RESIDU;
            try {
                Scan saved = scanUseCase.saveManual(currentUserId, manualLabelField.getValue(), chosenCat, chosenSub);
                manualWizardPanel.setVisible(false);
                fallbackPanel.setVisible(false);
                renderScanResult(saved, null);
                ViewHelpers.showSuccess("Hasil manual disimpan ke riwayat.");
            } catch (DomainException ex) {
                ViewHelpers.showError(ex.getMessage());
            }
        });
        saveManualBtn.addClassName("pp-primary-btn");
        saveManualBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button closeWizardBtn = new Button("Tutup", e -> manualWizardPanel.setVisible(false));
        closeWizardBtn.addClassName("pp-touch-btn");

        Div actions = new Div(closeWizardBtn, saveManualBtn);
        actions.addClassName("pp-dialog-actions");

        manualWizardPanel.add(wizardHeading, q1Organic, q2Hazardous, q3Material, manualLabelField, actions);
    }

    private void onImageSelected(byte[] bytes) {
        try {
            ProcessedImage processed = imageProcessor.process(bytes);
            ProcessedImage preview = imageProcessor.thumbnail(processed, 360);
            this.pendingImageBytes = bytes;
            previewImage.setSrc("data:image/jpeg;base64," + Base64.getEncoder().encodeToString(preview.bytes()));
            idlePanel.setVisible(false);
            previewPanel.setVisible(true);
            fallbackPanel.setVisible(false);
            resultPanel.setVisible(false);
        } catch (DomainException e) {
            uploadZone.clearFileList();
            ViewHelpers.showError(e.getMessage());
        }
    }

    private void submitPhotoScan() {
        if (pendingImageBytes == null || pendingImageBytes.length == 0) {
            ViewHelpers.showError("Pilih atau ambil foto terlebih dahulu.");
            return;
        }
        final byte[] raw = pendingImageBytes;
        final boolean savePhoto = Boolean.TRUE.equals(savePhotoCheckbox.getValue());
        final UI ui = UI.getCurrent();
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        this.activeCancelled = cancelled;

        previewPanel.setVisible(false);
        fallbackPanel.setVisible(false);
        manualWizardPanel.setVisible(false);
        resultPanel.setVisible(false);
        loadingStatus.setText("Memeriksa foto dan mengenali benda... biasanya kurang dari 8 detik.");
        loadingPanel.setVisible(true);

        CompletableFuture.supplyAsync(() -> scanUseCase.scanImage(currentUserId, raw, savePhoto))
                .whenComplete((outcome, err) -> {
                    if (cancelled.get() || ui == null || !ui.isAttached()) {
                        return;
                    }
                    try {
                        ui.access(() -> {
                            if (cancelled.get()) {
                                return;
                            }
                            loadingPanel.setVisible(false);
                            if (err != null) {
                                Throwable cause = err.getCause() != null ? err.getCause() : err;
                                handleScanFailure(cause, "");
                            } else {
                                refreshQuotaBadge();
                                renderScanResult(outcome.scan(), outcome);
                            }
                        });
                    } catch (UIDetachedException ignored) {
                    }
                });
    }

    private void cancelAsyncScan() {
        if (activeCancelled != null) {
            activeCancelled.set(true);
        }
        loadingPanel.setVisible(false);
        previewPanel.setVisible(true);
        ViewHelpers.showError("Pemindaian dibatalkan.");
    }

    private void submitTextScan(String query) {
        fallbackPanel.setVisible(false);
        manualWizardPanel.setVisible(false);
        try {
            ScanOutcome outcome = scanUseCase.scanText(currentUserId, query);
            refreshQuotaBadge();
            renderScanResult(outcome.scan(), outcome);
        } catch (DomainException e) {
            handleScanFailure(e, query == null ? "" : query.trim());
        }
    }

    private void handleScanFailure(Throwable cause, String suggestedLabel) {
        if (cause instanceof AiUnavailableException || cause instanceof QuotaExceededException) {
            showFallbackBanner(cause.getMessage(), suggestedLabel);
            if (pendingImageBytes != null) {
                previewPanel.setVisible(true);
            }
            ViewHelpers.showError(cause.getMessage());
            return;
        }
        if (pendingImageBytes != null) {
            previewPanel.setVisible(true);
        }
        String msg = cause.getMessage() != null ? cause.getMessage() : "Gagal memproses pemindaian.";
        ViewHelpers.showError(msg);
    }

    private void showFallbackBanner(String message, String suggestedLabel) {
        fallbackPanel.removeAll();
        fallbackPanel.setClassName("pp-banner pp-banner--warn");

        Paragraph text = new Paragraph(message);
        text.addClassName("pp-muted");

        Button toDictBtn = new Button("Cari di Kamus", e -> selectTab(false));
        toDictBtn.addClassName("pp-touch-btn");

        Button manualBtn = new Button("Pilih manual", e -> showManualWizard(suggestedLabel));
        manualBtn.addClassName("pp-touch-btn");
        manualBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div btns = new Div(toDictBtn, manualBtn);
        btns.addClassName("pp-row-wrap");

        fallbackPanel.add(text, btns);
        fallbackPanel.setVisible(true);
    }

    private void showManualWizard(String initialLabel) {
        if (initialLabel != null && !initialLabel.isBlank()) {
            manualLabelField.setValue(initialLabel);
        }
        manualWizardPanel.setVisible(true);
    }

    private void renderScanResult(Scan scan, ScanOutcome outcome) {
        resultPanel.removeAll();
        resultPanel.addClassName("pp-card");
        resultPanel.setVisible(true);

        if (scan.getStatus() == ScanStatus.NOT_WASTE) {
            H2 heading = new H2("Benda sampah belum terdeteksi");
            heading.addClassName("pp-h2");
            heading.getElement().setAttribute("tabindex", "-1");

            String tip = outcome != null
                    ? presenter.imageQualityHint(outcome.imageQuality())
                    : presenter.imageQualityHint(org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality.NO_OBJECT);
            Div warn = new Div();
            warn.addClassNames("pp-banner", "pp-banner--warn");
            warn.add(new Paragraph(tip));

            Button retryBtn = new Button("Coba foto lain", e -> resetToIdle());
            retryBtn.addClassName("pp-touch-btn");
            retryBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            Button manualBtn = new Button("Pilih manual", e -> showManualWizard(""));
            manualBtn.addClassName("pp-touch-btn");

            Div actions = new Div(retryBtn, manualBtn);
            actions.addClassName("pp-row-wrap");

            resultPanel.add(heading, warn, actions);
            heading.getElement().callJsFunction("focus");
            return;
        }

        List<ScanItem> items = scan.getItems();
        String titleText = items.size() > 1 ? "Ditemukan " + items.size() + " benda" : "Hasil Identifikasi";
        H2 heading = new H2(titleText);
        heading.addClassName("pp-h2");
        heading.getElement().setAttribute("tabindex", "-1");
        resultPanel.add(heading);

        if (scan.needsReview()) {
            Div unsure = new Div();
            unsure.addClassNames("pp-banner", "pp-banner--warn");
            Paragraph msg = new Paragraph("AI kurang yakin. Cek lagi atau pilih kategorinya sendiri.");
            msg.addClassName("pp-small");
            Button pickOwn = new Button("Pilih kategori sendiri", e -> showManualWizard(items.get(0).getLabel()));
            pickOwn.addClassName("pp-touch-btn");
            Button openDict = new Button("Cari di Kamus", e -> selectTab(false));
            openDict.addClassName("pp-touch-btn");
            unsure.add(msg, new Div(pickOwn, openDict));
            resultPanel.add(unsure);
        }

        for (int i = 0; i < items.size(); i++) {
            ScanItem item = items.get(i);
            final boolean isPrimary = (i == 0);
            ResultCard card = new ResultCard(item, scan.getSource(), presenter, isPrimary, (correct, correctedCategory) -> {
                try {
                    scanUseCase.giveFeedback(currentUserId, scan.getId(), item.getId(), correct, correctedCategory);
                    Scan updated = scanUseCase.getScan(currentUserId, scan.getId());
                    ViewHelpers.showSuccess("Terima kasih! Masukanmu membantu kami jadi lebih akurat.");
                    renderScanResult(updated, outcome);
                } catch (DomainException ex) {
                    ViewHelpers.showError(ex.getMessage());
                }
            });
            resultPanel.add(card);
        }

        Button scanAgain = new Button("Pindai Lagi", e -> resetToIdle());
        scanAgain.addClassName("pp-touch-btn");
        resultPanel.add(scanAgain);

        heading.getElement().callJsFunction("focus");
    }

    private void updateSuggestions(String raw) {
        suggestionsBox.removeAll();
        if (raw == null || raw.trim().length() < 2) {
            suggestionsBox.setVisible(false);
            return;
        }
        List<DictionaryEntry> matches = dictionaryUseCase.search(raw.trim(), null, 6);
        if (matches.isEmpty()) {
            suggestionsBox.setVisible(false);
            return;
        }
        for (DictionaryEntry entry : matches) {
            Button chip = new Button(entry.getName() + " (" + entry.getCategory().getLabel() + ")", e -> {
                textInput.setValue(entry.getName());
                submitTextScan(entry.getName());
            });
            chip.addClassName("pp-chip");
            suggestionsBox.add(chip);
        }
        suggestionsBox.setVisible(true);
    }

    private void resetToIdle() {
        pendingImageBytes = null;
        if (uploadZone != null) {
            uploadZone.clearFileList();
        }
        previewPanel.setVisible(false);
        loadingPanel.setVisible(false);
        fallbackPanel.setVisible(false);
        resultPanel.setVisible(false);
        idlePanel.setVisible(true);
        selectTab(true);
    }

    private void selectTab(boolean photoActive) {
        photoTabPanel.setVisible(photoActive);
        textTabPanel.setVisible(!photoActive);
        photoTabBtn.getElement().setAttribute("aria-selected", String.valueOf(photoActive));
        textTabBtn.getElement().setAttribute("aria-selected", String.valueOf(!photoActive));
        if (photoActive) {
            photoTabBtn.addClassName("pp-chip--active");
            textTabBtn.removeClassName("pp-chip--active");
        } else {
            textTabBtn.addClassName("pp-chip--active");
            photoTabBtn.removeClassName("pp-chip--active");
        }
    }

    private void refreshQuotaBadge() {
        int remaining = scanUseCase.remainingQuota(currentUserId);
        quotaBadge.setText("Sisa " + remaining + " dari " + dailyLimit + " kuota AI hari ini");
    }

    private void openPrivacyDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Data yang Dikirim ke AI");
        dialog.setWidth("min(92vw, 480px)");
        dialog.setCloseOnEsc(true);

        Paragraph p1 = new Paragraph("1. Foto diperkecil maksimal 1280 piksel dan seluruh metadata EXIF/lokasi GPS dihapus sebelum dikirim.");
        Paragraph p2 = new Paragraph("2. Jika memakai pencarian teks di luar kamus, hanya nama benda yang kamu ketik yang dikirim.");
        Paragraph p3 = new Paragraph("3. Username, nama lengkap, ID akun, dan riwayat lain tidak pernah dikirim ke layanan AI.");
        dialog.add(p1, p2, p3);

        Button close = new Button("Mengerti", e -> dialog.close());
        close.addClassName("pp-touch-btn");
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(close);
        dialog.open();
    }
}
