package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.UnorderedList;
import com.vaadin.flow.component.select.Select;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.DisposalGuide;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.DisposalGuides;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Kartu hasil klasifikasi satu benda sampah lengkap dengan panduan pembuangan
 * terkurasi, peringatan B3, dan umpan balik pengguna.
 */
public class ResultCard extends Div {

    public ResultCard(
            ScanItem item,
            ScanSource source,
            ScanPresenter presenter,
            boolean primaryFeedbackIds,
            BiConsumer<Boolean, WasteCategory> onFeedback
    ) {
        addClassName("pp-card");

        WasteCategory effectiveCategory = item.effectiveCategory();
        WasteSubCategory effectiveSub = (item.getSubCategory() != null && item.getSubCategory().parent() == effectiveCategory)
                ? item.getSubCategory()
                : null;
        DisposalGuide guide = DisposalGuides.forItem(effectiveCategory, effectiveSub);

        Div topRow = new Div();
        topRow.addClassName("pp-row-between");

        Div badges = new Div();
        badges.addClassName("pp-row-wrap");
        badges.add(new CategoryBadge(effectiveCategory));
        if (effectiveSub != null) {
            Span subPill = new Span(effectiveSub.getLabel());
            subPill.addClassName("pp-pill");
            badges.add(subPill);
        }
        Span sourcePill = new Span(presenter.sourceLabel(source));
        sourcePill.addClassName("pp-pill");
        badges.add(sourcePill);

        topRow.add(badges, new ConfidenceMeter(item.getConfidence(), presenter));
        add(topRow);

        H3 itemTitle = new H3(item.getLabel());
        itemTitle.addClassName("pp-h3");
        add(itemTitle);

        Span srSummary = new Span(presenter.screenReaderSummary(item));
        srSummary.addClassName("pp-small");
        add(srSummary);

        if (item.getReason() != null && !item.getReason().isBlank()) {
            Paragraph reason = new Paragraph("Alasan: " + item.getReason());
            reason.addClassName("pp-muted");
            add(reason);
        }

        if (item.needsCaution()) {
            Div caution = new Div();
            caution.addClassName("pp-warning-callout");
            Span cautionTitle = new Span("Perlu kehati-hatian (B3)");
            Paragraph cautionText = new Paragraph(
                    "Keyakinan AI di bawah 60%, tetapi benda ini terindikasi berisiko B3. Perlakukan dengan hati-hati atau periksa ulang.");
            cautionText.addClassName("pp-small");
            caution.add(cautionTitle, cautionText);
            add(caution);
        }

        if (!guide.warnings().isEmpty()) {
            Div warningBox = new Div();
            warningBox.addClassName("pp-warning-callout");
            Span warningHeading = new Span("Peringatan Keselamatan (" + guide.binColorName() + ")");
            UnorderedList warnList = new UnorderedList();
            for (String warning : guide.warnings()) {
                warnList.add(new ListItem(warning));
            }
            warningBox.add(warningHeading, warnList);
            add(warningBox);
        }

        Div guideSection = new Div();
        guideSection.addClassName("pp-row-wrap");

        Paragraph binNote = new Paragraph("Tempat sampah disarankan: " + guide.binColorName());
        binNote.addClassName("pp-small");
        add(binNote);

        addStepGroup("Persiapan", guide.preparationSteps());
        addStepGroup("Cara membuang", guide.disposalSteps());

        Paragraph dropOff = new Paragraph("Titik pembuangan: " + guide.dropOffHint());
        dropOff.addClassName("pp-small");
        Paragraph localNote = new Paragraph(DisposalGuides.localRuleNote());
        localNote.addClassName("pp-small");
        add(dropOff, localNote);

        if (onFeedback != null) {
            add(buildFeedbackSection(item, primaryFeedbackIds, onFeedback));
        }
    }

    private void addStepGroup(String heading, List<String> steps) {
        if (steps == null || steps.isEmpty()) {
            return;
        }
        Span label = new Span(heading);
        label.addClassName("pp-small");
        UnorderedList list = new UnorderedList();
        for (String step : steps) {
            list.add(new ListItem(step));
        }
        add(label, list);
    }

    private Div buildFeedbackSection(
            ScanItem item,
            boolean primaryFeedbackIds,
            BiConsumer<Boolean, WasteCategory> onFeedback
    ) {
        Div section = new Div();
        section.addClassName("pp-card");

        Span statusText = new Span(feedbackStatusLabel(item));
        statusText.addClassName("pp-small");

        Button confirmBtn = new Button("Ya, benar");
        confirmBtn.addClassName("pp-touch-btn");
        confirmBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        if (primaryFeedbackIds) {
            confirmBtn.setId("feedback-correct");
        }

        Button wrongBtn = new Button("Bukan, ubah kategori");
        wrongBtn.addClassName("pp-touch-btn");
        if (primaryFeedbackIds) {
            wrongBtn.setId("feedback-wrong");
        }

        Div correctionRow = new Div();
        correctionRow.addClassName("pp-row-wrap");
        correctionRow.setVisible(false);

        List<WasteCategory> choices = Arrays.stream(WasteCategory.values())
                .filter(c -> c != item.getCategory())
                .toList();
        Select<WasteCategory> categorySelect = new Select<>();
        categorySelect.setLabel("Pilih kategori yang benar");
        categorySelect.setItems(choices);
        categorySelect.setItemLabelGenerator(WasteCategory::getLabel);
        if (item.getCorrectedCategory() != null) {
            categorySelect.setValue(item.getCorrectedCategory());
        } else {
            categorySelect.setValue(choices.get(0));
        }

        Button saveCorrectionBtn = new Button("Simpan koreksi", e -> {
            WasteCategory chosen = categorySelect.getValue();
            onFeedback.accept(false, chosen);
        });
        saveCorrectionBtn.addClassName("pp-touch-btn");
        saveCorrectionBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        correctionRow.add(categorySelect, saveCorrectionBtn);

        confirmBtn.addClickListener(e -> {
            correctionRow.setVisible(false);
            onFeedback.accept(true, null);
        });

        wrongBtn.addClickListener(e -> correctionRow.setVisible(!correctionRow.isVisible()));

        Div btnRow = new Div(confirmBtn, wrongBtn);
        btnRow.addClassName("pp-row-wrap");
        section.add(statusText, btnRow, correctionRow);
        return section;
    }

    private static String feedbackStatusLabel(ScanItem item) {
        if (item.getFeedback() == FeedbackStatus.CONFIRMED) {
            return "Terima kasih! Kamu menandai hasil ini sudah benar.";
        }
        if (item.getFeedback() == FeedbackStatus.CORRECTED && item.getCorrectedCategory() != null) {
            return "Terima kasih! Dikoreksi menjadi: " + item.getCorrectedCategory().getLabel() + ".";
        }
        return "Hasilnya sudah benar?";
    }
}
