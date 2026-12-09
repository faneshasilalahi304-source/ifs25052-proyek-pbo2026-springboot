package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanFilter;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.CategoryBadge;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.ConfirmDeleteDialog;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.ResultCard;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Halaman riwayat pindai pengguna ({@code /history}) dengan filter tersimpan di URL,
 * kartu tanpa elemen interaktif bersarang, paginasi, dialog detail, dan hapus terkonfirmasi.
 */
@Route(value = "history", layout = MainLayout.class)
@PageTitle("Riwayat Pindai - PilahPintar")
public class HistoryView extends Div implements BeforeEnterObserver {

    private static final int PAGE_SIZE = 12;

    private final ScanUseCase scanUseCase;
    private final ScanPresenter presenter;
    private final Clock clock;

    private final Div chipRow = new Div();
    private final DatePicker fromPicker = new DatePicker("Dari tanggal");
    private final DatePicker toPicker = new DatePicker("Sampai tanggal");
    private final Button unsureBtn = new Button("Perlu dicek");
    private final Select<SortOption> sortSelect = new Select<>();
    private final Div listContainer = new Div();
    private final Button loadMoreBtn = new Button("Muat lebih banyak");

    private final Map<WasteCategory, Button> categoryChips = new LinkedHashMap<>();
    private Button allChip;

    private WasteCategory selectedCategory;
    private boolean onlyUnsure;
    private int visibleLimit = PAGE_SIZE;
    private int currentUserId;
    private boolean ready;

    public HistoryView(ScanUseCase scanUseCase, ScanPresenter presenter, Clock clock) {
        this.scanUseCase = scanUseCase;
        this.presenter = presenter;
        this.clock = clock;

        ViewHelpers.configureMainRegion(this, "Riwayat Pindai");
        addClassNames("pp-page");
        add(new PageHeader("Riwayat Pindai", "Semua hasil pemindaian milikmu tersimpan di sini."));

        User user = AuthSession.getUser().orElse(null);
        if (user == null) {
            return;
        }
        this.currentUserId = user.getId();

        Div filterCard = PageCard.create();
        chipRow.addClassName("pp-chip-row");

        allChip = new Button("Semua", e -> {
            selectedCategory = null;
            resetAndReload(true);
        });
        allChip.addClassName("pp-chip");
        chipRow.add(allChip);

        for (WasteCategory category : WasteCategory.values()) {
            Button chip = new Button(category.getLabel(), e -> {
                selectedCategory = category;
                resetAndReload(true);
            });
            chip.addClassName("pp-chip");
            categoryChips.put(category, chip);
            chipRow.add(chip);
        }

        unsureBtn.addClassName("pp-chip");
        unsureBtn.addClickListener(e -> {
            onlyUnsure = !onlyUnsure;
            resetAndReload(true);
        });
        chipRow.add(unsureBtn);

        Div controlsRow = new Div();
        controlsRow.addClassName("pp-row-wrap");

        fromPicker.addValueChangeListener(e -> {
            if (ready) {
                resetAndReload(true);
            }
        });
        toPicker.addValueChangeListener(e -> {
            if (ready) {
                resetAndReload(true);
            }
        });

        sortSelect.setLabel("Urutkan");
        sortSelect.setItems(SortOption.values());
        sortSelect.setItemLabelGenerator(SortOption::getLabel);
        sortSelect.setValue(SortOption.NEWEST);
        sortSelect.addValueChangeListener(e -> {
            if (ready) {
                resetAndReload(true);
            }
        });

        controlsRow.add(fromPicker, toPicker, sortSelect);
        filterCard.add(chipRow, controlsRow);
        add(filterCard);

        listContainer.setId("history-list");
        add(listContainer);

        loadMoreBtn.setId("history-load-more");
        loadMoreBtn.addClassName("pp-touch-btn");
        loadMoreBtn.addClickListener(e -> {
            visibleLimit += PAGE_SIZE;
            reloadList();
        });
        add(loadMoreBtn);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (currentUserId == 0) {
            return;
        }
        ready = false;
        Map<String, List<String>> params = event.getLocation().getQueryParameters().getParameters();
        selectedCategory = parseCategory(firstParam(params, "cat"));
        LocalDate from = parseDate(firstParam(params, "from"));
        LocalDate to = parseDate(firstParam(params, "to"));
        onlyUnsure = "true".equalsIgnoreCase(firstParam(params, "unsure"));
        SortOption sort = parseSort(firstParam(params, "sort"));

        fromPicker.setValue(from);
        toPicker.setValue(to);
        sortSelect.setValue(sort);
        visibleLimit = PAGE_SIZE;
        ready = true;
        reloadList();
    }

    private void resetAndReload(boolean syncUrl) {
        visibleLimit = PAGE_SIZE;
        if (syncUrl) {
            syncQueryParams();
        }
        reloadList();
    }

    private void syncQueryParams() {
        Map<String, List<String>> map = new LinkedHashMap<>();
        if (selectedCategory != null) {
            map.put("cat", List.of(selectedCategory.name()));
        }
        if (fromPicker.getValue() != null) {
            map.put("from", List.of(fromPicker.getValue().toString()));
        }
        if (toPicker.getValue() != null) {
            map.put("to", List.of(toPicker.getValue().toString()));
        }
        if (onlyUnsure) {
            map.put("unsure", List.of("true"));
        }
        if (sortSelect.getValue() != null && sortSelect.getValue() != SortOption.NEWEST) {
            map.put("sort", List.of(sortSelect.getValue().name()));
        }
        UI.getCurrent().getPage().getHistory().replaceState(null, new Location("history", new QueryParameters(map)));
    }

    private void reloadList() {
        updateChipStyles();
        listContainer.removeAll();
        listContainer.removeClassName("pp-history-grid");

        ScanFilter filter = new ScanFilter(selectedCategory, fromPicker.getValue(), toPicker.getValue(), onlyUnsure);
        List<Scan> all = scanUseCase.history(currentUserId, filter, sortSelect.getValue());

        if (all.isEmpty()) {
            loadMoreBtn.setVisible(false);
            RouterLink scanLink = new RouterLink("Pindai Sampah Sekarang", ScanView.class);
            scanLink.addClassName("pp-link");
            listContainer.add(new EmptyState("Tidak Ada Riwayat Cocok", presenter.emptyHistoryMessage(), scanLink));
            return;
        }

        listContainer.addClassName("pp-history-grid");
        int count = Math.min(visibleLimit, all.size());
        LocalDateTime now = LocalDateTime.now(clock);

        for (int i = 0; i < count; i++) {
            listContainer.add(buildHistoryCard(all.get(i), now));
        }
        loadMoreBtn.setVisible(count < all.size());
    }

    private Div buildHistoryCard(Scan scan, LocalDateTime now) {
        Div card = new Div();
        card.addClassName("pp-history-card");

        String primaryTitle = scan.getItems().isEmpty()
                ? "Bukan sampah"
                : scan.getItems().get(0).getLabel();

        // Seluruh area utama kartu adalah satu tombol tanpa elemen interaktif bersarang
        NativeButton openBtn = new NativeButton();
        openBtn.addClickListener(e -> openDetailDialog(scan.getId()));
        openBtn.addClassName("pp-history-open-btn");

        Div thumbOrBadge = new Div();
        if (scan.getImagePath() != null && !scan.getImagePath().isBlank()) {
            Image thumb = new Image("/uploads/" + presenter.thumbnailPath(scan.getImagePath()), primaryTitle);
            thumb.addClassName("pp-thumb");
            thumb.getElement().setAttribute("width", "88");
            thumb.getElement().setAttribute("height", "88");
            thumb.getElement().setAttribute("loading", "lazy");
            thumb.getElement().setAttribute("decoding", "async");
            thumbOrBadge.add(thumb);
        }

        Div summary = new Div();
        H2 title = new H2(primaryTitle);
        title.addClassName("pp-h3");
        summary.add(title);

        if (!scan.getItems().isEmpty()) {
            ScanItem first = scan.getItems().get(0);
            Div metaRow = new Div();
            metaRow.addClassName("pp-row-wrap");
            metaRow.add(new CategoryBadge(first.effectiveCategory()));
            Span conf = new Span(presenter.formatConfidenceWithLabel(first.getConfidence()));
            conf.addClassName("pp-small");
            metaRow.add(conf);
            summary.add(metaRow);
        }

        Span time = new Span(presenter.formatRelativeTime(scan.getCreatedAt(), now)
                + " | " + presenter.sourceLabel(scan.getSource()));
        time.addClassName("pp-small");
        summary.add(time);

        if (scan.getImagePath() != null && !scan.getImagePath().isBlank()) {
            openBtn.add(thumbOrBadge);
        }
        openBtn.add(summary);

        // Aksi sekunder (hapus) terpisah di luar tombol kartu utama
        Div footer = new Div();
        footer.addClassName("pp-history-card-footer");
        Span countInfo = new Span(scan.getItems().size() + " benda");
        countInfo.addClassName("pp-small");

        Button deleteBtn = new Button("Hapus", e -> ConfirmDeleteDialog.open(
                "Hapus Riwayat",
                "Yakin ingin menghapus riwayat \"" + primaryTitle + "\"? Foto terkait juga akan dihapus.",
                "Hapus",
                () -> {
                    try {
                        scanUseCase.deleteScan(currentUserId, scan.getId());
                        ViewHelpers.showSuccess("Riwayat berhasil dihapus.");
                        reloadList();
                    } catch (DomainException ex) {
                        ViewHelpers.showError(ex.getMessage());
                    }
                }
        ));
        deleteBtn.addClassName("pp-touch-btn");
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
        deleteBtn.getElement().setAttribute("aria-label", "Hapus riwayat " + primaryTitle);

        footer.add(countInfo, deleteBtn);
        card.add(openBtn, footer);
        return card;
    }

    private void openDetailDialog(int scanId) {
        Scan scan;
        try {
            scan = scanUseCase.getScan(currentUserId, scanId);
        } catch (DomainException ex) {
            ViewHelpers.showError(ex.getMessage());
            return;
        }

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Detail Hasil Pindai");
        dialog.setWidth("min(94vw, 680px)");
        dialog.setCloseOnEsc(true);

        Div body = new Div();
        body.addClassName("pp-row-wrap");
        renderDialogContent(dialog, body, scan);

        Button closeBtn = new Button("Tutup", e -> dialog.close());
        closeBtn.addClassName("pp-touch-btn");
        closeBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.add(body);
        dialog.getFooter().add(closeBtn);
        dialog.open();
    }

    private void renderDialogContent(Dialog dialog, Div body, Scan scan) {
        body.removeAll();
        if (scan.getImagePath() != null && !scan.getImagePath().isBlank()) {
            String alt = scan.getItems().isEmpty() ? "Foto pindai" : scan.getItems().get(0).getLabel();
            Image photo = new Image("/uploads/" + scan.getImagePath(), alt);
            photo.addClassName("pp-preview-img");
            photo.getElement().setAttribute("decoding", "async");
            body.add(photo);
        }

        Span dateInfo = new Span("Waktu: " + presenter.formatDateTime(scan.getCreatedAt()));
        dateInfo.addClassName("pp-small");
        body.add(dateInfo);

        if (scan.getItems().isEmpty()) {
            body.add(new H3("Foto tidak terdeteksi sebagai benda sampah."));
            return;
        }

        for (ScanItem item : scan.getItems()) {
            ResultCard card = new ResultCard(item, scan.getSource(), presenter, false, (correct, correctedCategory) -> {
                try {
                    scanUseCase.giveFeedback(currentUserId, scan.getId(), item.getId(), correct, correctedCategory);
                    ViewHelpers.showSuccess("Terima kasih! Masukanmu membantu kami jadi lebih akurat.");
                    Scan updated = scanUseCase.getScan(currentUserId, scan.getId());
                    renderDialogContent(dialog, body, updated);
                    reloadList();
                } catch (DomainException ex) {
                    ViewHelpers.showError(ex.getMessage());
                }
            });
            body.add(card);
        }
    }

    private void updateChipStyles() {
        setChipActive(allChip, selectedCategory == null);
        categoryChips.forEach((cat, btn) -> setChipActive(btn, cat == selectedCategory));
        setChipActive(unsureBtn, onlyUnsure);
        unsureBtn.getElement().setAttribute("aria-pressed", String.valueOf(onlyUnsure));
    }

    private static void setChipActive(Button btn, boolean active) {
        if (active) {
            btn.addClassName("pp-chip--active");
        } else {
            btn.removeClassName("pp-chip--active");
        }
    }

    private static String firstParam(Map<String, List<String>> params, String key) {
        List<String> values = params.get(key);
        return (values == null || values.isEmpty()) ? null : values.get(0);
    }

    private static WasteCategory parseCategory(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return WasteCategory.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static SortOption parseSort(String raw) {
        if (raw == null || raw.isBlank()) {
            return SortOption.NEWEST;
        }
        try {
            return SortOption.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return SortOption.NEWEST;
        }
    }
}
