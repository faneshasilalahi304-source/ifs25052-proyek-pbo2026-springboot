package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.DomainException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.CategoryBadge;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.ConfirmDeleteDialog;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Halaman pengelolaan Kamus Sampah khusus ADMIN ({@code /admin/dictionary}).
 */
@Route(value = "admin/dictionary", layout = MainLayout.class)
@PageTitle("Kelola Kamus - PilahPintar")
public class DictionaryAdminView extends Div implements BeforeEnterObserver {

    private static final int PAGE_SIZE = 20;

    private final IUserRepository userRepository;
    private final DictionaryUseCase dictionaryUseCase;
    private final TextField searchField = new TextField("Cari entri kamus");
    private final Grid<DictionaryEntry> grid = new Grid<>(DictionaryEntry.class, false);
    private final Button loadMoreBtn = new Button("Muat lebih banyak");
    private User currentAdmin;
    private int visibleLimit = PAGE_SIZE;

    public DictionaryAdminView(IUserRepository userRepository, DictionaryUseCase dictionaryUseCase) {
        this.userRepository = userRepository;
        this.dictionaryUseCase = dictionaryUseCase;
        ViewHelpers.configureMainRegion(this, "Kelola Kamus Sampah");
        addClassNames("pp-page");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.resolveUser(userRepository);
        if (current.isEmpty() || !current.get().isAdmin()) {
            event.forwardTo(DashboardView.class);
            return;
        }
        this.currentAdmin = current.get();
        buildUi();
    }

    private void buildUi() {
        removeAll();
        Button addBtn = new Button("Tambah Entri", e -> openFormDialog(null));
        addBtn.addClassName("pp-touch-btn");
        addBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        add(new PageHeader("Kelola Kamus Sampah", "Tambah, perbarui, atau hapus entri kamus referensi.", addBtn));

        Div card = PageCard.create();
        searchField.setWidthFull();
        searchField.setPlaceholder("Cari nama benda...");
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setValueChangeTimeout(300);
        searchField.addValueChangeListener(e -> {
            visibleLimit = PAGE_SIZE;
            refreshGrid();
        });

        grid.removeAllColumns();
        grid.setAllRowsVisible(true);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        grid.getElement().setAttribute("aria-label", "Tabel entri kamus sampah");

        grid.addColumn(DictionaryEntry::getName).setHeader("Nama Benda").setAutoWidth(true).setSortable(true);
        grid.addComponentColumn(entry -> new CategoryBadge(entry.getCategory())).setHeader("Kategori").setAutoWidth(true);
        grid.addColumn(e -> e.getSubCategory() == null ? "-" : e.getSubCategory().getLabel())
                .setHeader("Sub-kategori").setAutoWidth(true);
        grid.addColumn(e -> String.join(", ", e.getAliases())).setHeader("Alias").setAutoWidth(true);
        grid.addComponentColumn(entry -> {
            Button editBtn = new Button("Ubah", e -> openFormDialog(entry));
            editBtn.addClassName("pp-touch-btn");
            editBtn.getElement().setAttribute("aria-label", "Ubah " + entry.getName());

            Button delBtn = new Button("Hapus", e -> ConfirmDeleteDialog.open(
                    "Hapus Entri Kamus",
                    "Yakin ingin menghapus \"" + entry.getName() + "\" dari kamus?",
                    "Hapus",
                    () -> {
                        try {
                            dictionaryUseCase.remove(currentAdmin, entry.getId());
                            ViewHelpers.showSuccess("Entri kamus dihapus.");
                            refreshGrid();
                        } catch (DomainException ex) {
                            ViewHelpers.showError(ex.getMessage());
                        }
                    }
            ));
            delBtn.addClassName("pp-touch-btn");
            delBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
            delBtn.getElement().setAttribute("aria-label", "Hapus " + entry.getName());

            Div row = new Div(editBtn, delBtn);
            row.addClassName("pp-row-wrap");
            return row;
        }).setHeader("Aksi").setAutoWidth(true);

        loadMoreBtn.addClassName("pp-touch-btn");
        loadMoreBtn.addClickListener(e -> {
            visibleLimit += PAGE_SIZE;
            refreshGrid();
        });
        card.add(searchField, grid, loadMoreBtn);
        add(card);
        refreshGrid();
    }

    private void refreshGrid() {
        List<DictionaryEntry> items = dictionaryUseCase.search(searchField.getValue(), null, 0);
        int count = Math.min(visibleLimit, items.size());
        grid.setItems(items.subList(0, count));
        loadMoreBtn.setVisible(count < items.size());
    }

    private void openFormDialog(DictionaryEntry existing) {
        boolean isEdit = existing != null;
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(isEdit ? "Ubah Entri Kamus" : "Tambah Entri Kamus");
        dialog.setWidth("min(94vw, 520px)");
        dialog.setCloseOnEsc(false);

        Div errorBox = new Div();
        errorBox.addClassName("pp-inline-error");
        errorBox.getElement().setAttribute("role", "alert");
        errorBox.setVisible(false);

        TextField nameField = new TextField("Nama Benda");
        nameField.setWidthFull();
        nameField.setRequiredIndicatorVisible(true);

        TextField aliasesField = new TextField("Alias (pisahkan dengan koma, maks. 10)");
        aliasesField.setWidthFull();

        Select<WasteCategory> catSelect = new Select<>();
        catSelect.setLabel("Kategori");
        catSelect.setItems(WasteCategory.values());
        catSelect.setItemLabelGenerator(WasteCategory::getLabel);
        catSelect.setWidthFull();

        Select<WasteSubCategory> subSelect = new Select<>();
        subSelect.setLabel("Sub-kategori");
        subSelect.setEmptySelectionAllowed(true);
        subSelect.setEmptySelectionCaption("Tidak ada");
        subSelect.setItemLabelGenerator(sub -> sub == null ? "Tidak ada" : sub.getLabel());
        subSelect.setWidthFull();

        TextArea tipField = new TextArea("Tips Singkat (maks. 300 karakter)");
        tipField.setWidthFull();

        if (isEdit) {
            nameField.setValue(existing.getName());
            aliasesField.setValue(String.join(", ", existing.getAliases()));
            catSelect.setValue(existing.getCategory());
            updateSubCategories(subSelect, existing.getCategory(), existing.getSubCategory());
            if (existing.getTip() != null) {
                tipField.setValue(existing.getTip());
            }
        } else {
            catSelect.setValue(WasteCategory.ANORGANIK);
            updateSubCategories(subSelect, WasteCategory.ANORGANIK, null);
        }

        catSelect.addValueChangeListener(e -> updateSubCategories(subSelect, e.getValue(), null));

        final boolean[] dirty = {false};
        nameField.addValueChangeListener(e -> dirty[0] = true);
        aliasesField.addValueChangeListener(e -> dirty[0] = true);
        catSelect.addValueChangeListener(e -> dirty[0] = true);
        subSelect.addValueChangeListener(e -> dirty[0] = true);
        tipField.addValueChangeListener(e -> dirty[0] = true);

        Runnable attemptClose = () -> {
            if (!dirty[0]) {
                dialog.close();
                return;
            }
            Dialog confirm = new Dialog();
            confirm.setHeaderTitle("Perubahan Belum Disimpan");
            confirm.setWidth("min(90vw, 400px)");
            confirm.add(new Paragraph("Perubahan pada formulir kamus belum disimpan. Tutup dialog?"));
            Button stay = new Button("Lanjut Edit", ev -> confirm.close());
            stay.addClassName("pp-touch-btn");
            Button discard = new Button("Tutup", ev -> {
                confirm.close();
                dialog.close();
            });
            discard.addClassName("pp-touch-btn");
            discard.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
            confirm.getFooter().add(stay, discard);
            confirm.open();
        };

        Button cancelBtn = new Button("Batal", e -> attemptClose.run());
        cancelBtn.addClassName("pp-touch-btn");

        Button saveBtn = new Button("Simpan", e -> {
            errorBox.setVisible(false);
            try {
                List<String> aliases = parseAliases(aliasesField.getValue());
                if (isEdit) {
                    dictionaryUseCase.update(currentAdmin, existing.getId(), nameField.getValue(),
                            aliases, catSelect.getValue(), subSelect.getValue(), tipField.getValue());
                } else {
                    dictionaryUseCase.add(currentAdmin, nameField.getValue(),
                            aliases, catSelect.getValue(), subSelect.getValue(), tipField.getValue());
                }
                dirty[0] = false;
                dialog.close();
                refreshGrid();
                ViewHelpers.showSuccess("Entri kamus berhasil disimpan.");
            } catch (DomainException ex) {
                errorBox.setText(ex.getMessage());
                errorBox.setVisible(true);
            }
        });
        saveBtn.addClassName("pp-touch-btn");
        saveBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.add(errorBox, nameField, aliasesField, catSelect, subSelect, tipField);
        dialog.getFooter().add(cancelBtn, saveBtn);
        dialog.open();
    }

    private static void updateSubCategories(
            Select<WasteSubCategory> subSelect,
            WasteCategory category,
            WasteSubCategory current
    ) {
        if (category == null) {
            subSelect.setItems(List.of());
            return;
        }
        List<WasteSubCategory> matching = Arrays.stream(WasteSubCategory.values())
                .filter(s -> s.parent() == category)
                .toList();
        subSelect.setItems(matching);
        subSelect.setValue(current != null && current.parent() == category ? current : null);
    }

    private static List<String> parseAliases(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        List<String> list = new ArrayList<>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list;
    }
}
