package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.DisposalGuide;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.DisposalGuides;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.CategoryBadge;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Halaman Kamus Sampah ({@code /dictionary}): pencarian teks cepat dan panduan per benda.
 */
@Route(value = "dictionary", layout = MainLayout.class)
@PageTitle("Kamus Sampah - PilahPintar")
public class DictionaryView extends Div {

    private static final int PAGE_SIZE = 24;

    private final DictionaryUseCase dictionaryUseCase;
    private final TextField searchField = new TextField("Cari nama sampah");
    private final Div resultsBox = new Div();
    private final Button loadMoreBtn = new Button("Muat lebih banyak");
    private final Map<WasteCategory, Button> chips = new LinkedHashMap<>();
    private final Button allChip;

    private WasteCategory selectedCategory;
    private int visibleLimit = PAGE_SIZE;

    public DictionaryView(DictionaryUseCase dictionaryUseCase) {
        this.dictionaryUseCase = dictionaryUseCase;
        ViewHelpers.configureMainRegion(this, "Kamus Sampah");
        addClassNames("pp-page");

        add(new PageHeader("Kamus Sampah", "Cari jenis sampah rumah tangga beserta tips dan langkah pembuangannya."));

        Div filterCard = PageCard.create();
        searchField.setWidthFull();
        searchField.setPlaceholder("Ketik nama benda, mis. botol plastik, sachet kopi, baterai...");
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setValueChangeTimeout(300);
        ViewHelpers.setInnerInputId(searchField, "dictionary-search", "Cari nama sampah");
        searchField.addAttachListener(e -> searchField.getElement().executeJs(
                "const input = this.inputElement || this.querySelector('input'); if (input) input.type = 'search';"
        ));
        searchField.addValueChangeListener(e -> {
            visibleLimit = PAGE_SIZE;
            refreshList();
        });

        Div chipRow = new Div();
        chipRow.addClassName("pp-chip-row");
        allChip = new Button("Semua", e -> {
            selectedCategory = null;
            visibleLimit = PAGE_SIZE;
            refreshList();
        });
        allChip.addClassName("pp-chip");
        chipRow.add(allChip);

        for (WasteCategory cat : WasteCategory.values()) {
            Button btn = new Button(cat.getLabel(), e -> {
                selectedCategory = cat;
                visibleLimit = PAGE_SIZE;
                refreshList();
            });
            btn.addClassName("pp-chip");
            chips.put(cat, btn);
            chipRow.add(btn);
        }

        filterCard.add(searchField, chipRow);
        add(filterCard);

        add(resultsBox);
        loadMoreBtn.addClassName("pp-touch-btn");
        loadMoreBtn.addClickListener(e -> {
            visibleLimit += PAGE_SIZE;
            refreshList();
        });
        add(loadMoreBtn);
        refreshList();
    }

    private void refreshList() {
        updateChips();
        resultsBox.removeAll();
        resultsBox.removeClassName("pp-history-grid");

        List<DictionaryEntry> entries = dictionaryUseCase.search(searchField.getValue(), selectedCategory, 0);
        if (entries.isEmpty()) {
            loadMoreBtn.setVisible(false);
            RouterLink scanLink = new RouterLink("Pindai Foto atau Tanya AI", ScanView.class);
            scanLink.addClassName("pp-link");
            resultsBox.add(new EmptyState(
                    "Benda Tidak Ditemukan",
                    "Tidak ketemu? Pindai fotonya atau tanya AI.",
                    scanLink
            ));
            return;
        }

        resultsBox.addClassName("pp-history-grid");
        int count = Math.min(visibleLimit, entries.size());
        for (int i = 0; i < count; i++) {
            DictionaryEntry entry = entries.get(i);
            Div card = PageCard.create();
            Div top = new Div();
            top.addClassName("pp-row-between");
            H2 title = new H2(entry.getName());
            title.addClassName("pp-h3");
            top.add(title, new CategoryBadge(entry.getCategory()));

            card.add(top);
            if (entry.getSubCategory() != null) {
                Span sub = new Span(entry.getSubCategory().getLabel());
                sub.addClassName("pp-pill");
                card.add(sub);
            }
            if (entry.getTip() != null && !entry.getTip().isBlank()) {
                Paragraph tip = new Paragraph(entry.getTip());
                tip.addClassName("pp-small");
                card.add(tip);
            }
            Button detailBtn = new Button("Lihat panduan", e -> openDetailDialog(entry));
            detailBtn.addClassName("pp-touch-btn");
            detailBtn.getElement().setAttribute("aria-label", "Lihat panduan untuk " + entry.getName());
            card.add(detailBtn);
            resultsBox.add(card);
        }
        loadMoreBtn.setVisible(count < entries.size());
    }

    private void openDetailDialog(DictionaryEntry entry) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(entry.getName());
        dialog.setWidth("min(92vw, 560px)");
        dialog.setCloseOnEsc(true);

        DisposalGuide guide = DisposalGuides.forItem(entry.getCategory(), entry.getSubCategory());

        Div body = new Div();
        body.addClassName("pp-dialog-scroll");
        body.getElement().setAttribute("tabindex", "0");
        body.getElement().setAttribute("role", "region");
        body.getElement().setAttribute("aria-label", "Panduan pembuangan " + entry.getName());

        Div badges = new Div();
        badges.addClassName("pp-row-wrap");
        badges.add(new CategoryBadge(entry.getCategory()));
        if (entry.getSubCategory() != null) {
            Span sub = new Span(entry.getSubCategory().getLabel());
            sub.addClassName("pp-pill");
            badges.add(sub);
        }
        body.add(badges);

        if (!entry.getAliases().isEmpty()) {
            Paragraph aliases = new Paragraph("Nama lain: " + String.join(", ", entry.getAliases()));
            aliases.addClassName("pp-small");
            body.add(aliases);
        }
        if (entry.getTip() != null && !entry.getTip().isBlank()) {
            Paragraph tip = new Paragraph("Tips: " + entry.getTip());
            tip.addClassName("pp-muted");
            body.add(tip);
        }

        if (!guide.warnings().isEmpty()) {
            Div warn = new Div();
            warn.addClassName("pp-warning-callout");
            warn.add(new Span("Peringatan Keselamatan (" + guide.binColorName() + ")"));
            UnorderedList warnList = new UnorderedList();
            guide.warnings().forEach(w -> warnList.add(new ListItem(w)));
            warn.add(warnList);
            body.add(warn);
        }

        body.add(new Paragraph("Tempat sampah: " + guide.binColorName()));
        body.add(buildList("Persiapan", guide.preparationSteps()));
        body.add(buildList("Cara membuang", guide.disposalSteps()));

        Paragraph dropOff = new Paragraph("Titik pembuangan: " + guide.dropOffHint());
        dropOff.addClassName("pp-small");
        Paragraph local = new Paragraph(DisposalGuides.localRuleNote());
        local.addClassName("pp-small");
        body.add(dropOff, local);
        dialog.add(body);

        Button close = new Button("Tutup", e -> dialog.close());
        close.addClassName("pp-touch-btn");
        close.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(close);
        dialog.open();
    }

    private static Div buildList(String heading, List<String> steps) {
        Div box = new Div();
        Span title = new Span(heading);
        title.addClassName("pp-small");
        UnorderedList ul = new UnorderedList();
        steps.forEach(s -> ul.add(new ListItem(s)));
        box.add(title, ul);
        return box;
    }

    private void updateChips() {
        setActive(allChip, selectedCategory == null);
        chips.forEach((cat, btn) -> setActive(btn, cat == selectedCategory));
    }

    private static void setActive(Button btn, boolean active) {
        if (active) {
            btn.addClassName("pp-chip--active");
        } else {
            btn.removeClassName("pp-chip--active");
        }
    }
}
