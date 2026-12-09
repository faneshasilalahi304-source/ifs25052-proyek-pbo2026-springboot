package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.WasteStats;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.CategoryBadge;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.StatCard;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Halaman beranda pengguna ({@code /}): CTA pindai cepat, statistik pribadi,
 * distribusi kategori, tips harian, dan 5 pindai terakhir.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Beranda - PilahPintar")
public class DashboardView extends Div {

    private static final List<String> DAILY_TIPS = List.of(
            "Bilas singkat botol plastik atau kaleng bekas minuman sebelum masuk wadah anorganik agar tidak mengotori sampah kering lainnya.",
            "Tutup kutub baterai bekas dengan selotip bening dan simpan di wadah kering terpisah sebelum disetor ke drop box B3.",
            "Kemasan sachet kopi berlapis plastik-aluminium sulit didaur ulang biasa; kosongkan isinya dan setor ke program daur ulang khusus atau residu.",
            "Tiriskan kuah sisa makanan sebelum masuk komposter agar tidak menimbulkan bau dan lalat.",
            "Lipat kardus hingga rata supaya menghemat ruang penyimpanan sebelum disetor ke bank sampah.",
            "Bungkus pecahan kaca dengan kardus tebal dan beri tanda peringatan agar tidak melukai petugas kebersihan.",
            "Jangan membuang obat kedaluwarsa ke kloset atau saluran air; kembalikan ke apotek atau puskesmas mitra."
    );

    public DashboardView(ScanUseCase scanUseCase, ScanPresenter presenter, Clock clock) {
        ViewHelpers.configureMainRegion(this, "Beranda PilahPintar");
        addClassNames("pp-page");

        User current = AuthSession.getUser().orElse(null);
        String greeting = current != null ? "Halo, " + current.getFullName() + "!" : "Halo!";
        add(new PageHeader(greeting, "Ketahui jenis sampahmu dan ikuti panduan pembuangan yang aman."));

        if (current == null) {
            return;
        }

        // Kartu CTA utama ke alur Pindai Sampah
        Div ctaCard = new Div();
        ctaCard.addClassName("pp-cta-card");
        Div ctaCopy = new Div();
        H2 ctaTitle = new H2("Pindai Sampah Sekarang");
        ctaTitle.addClassName("pp-h2");
        Paragraph ctaDesc = new Paragraph("Ambil foto sampah atau ketik namanya untuk mendapatkan kategori dan cara pembuangan.");
        ctaDesc.addClassName("pp-muted");
        ctaCopy.add(ctaTitle, ctaDesc);

        RouterLink scanBtn = new RouterLink("Pindai Sampah", ScanView.class);
        scanBtn.addClassName("pp-chip");
        scanBtn.addClassName("pp-chip--active");
        scanBtn.addClassName("pp-touch-btn");
        ctaCard.add(ctaCopy, scanBtn);
        add(ctaCard);

        // Statistik pribadi
        WasteStats stats = scanUseCase.stats(current.getId());
        String topCat = resolveTopCategory(stats);
        Div statsGrid = new Div();
        statsGrid.addClassName("pp-stats-grid");
        statsGrid.add(
                new StatCard("Total Pindai", String.valueOf(stats.totalScans()), stats.totalItems() + " benda tercatat"),
                new StatCard("Kategori Terbanyak", topCat, "Berdasarkan hasil pilahmu"),
                new StatCard("Pindai Pekan Ini", String.valueOf(stats.scansThisWeek()), "7 hari terakhir"),
                new StatCard("Jumlah Koreksi", String.valueOf(stats.correctedCount()), "Umpan balik koreksi")
        );
        add(statsGrid);

        // Distribusi kategori (batang CSS dengan angka tertulis)
        Div distCard = PageCard.create();
        H2 distTitle = new H2("Distribusi Kategori");
        distTitle.addClassName("pp-h2");
        distCard.add(distTitle);

        int totalItems = Math.max(1, stats.totalItems());
        for (WasteCategory cat : WasteCategory.values()) {
            int count = stats.byCategory().getOrDefault(cat, 0);
            int pct = stats.totalItems() == 0 ? 0 : (int) Math.round((count * 100.0) / totalItems);

            Div row = new Div();
            row.addClassName("pp-bar-row");

            Div meta = new Div();
            meta.addClassName("pp-bar-meta");
            Span countLabel = new Span(count + " benda (" + pct + "%)");
            countLabel.addClassName("pp-small");
            meta.add(new CategoryBadge(cat), countLabel);

            Div track = new Div();
            track.addClassName("pp-bar-track");
            Div fill = new Div();
            fill.addClassName("pp-bar-fill");
            fill.addClassName("pp-bar-fill--" + ViewHelpers.categoryCssSuffix(cat));
            fill.getStyle().set("width", pct + "%");
            track.add(fill);

            row.add(meta, track);
            distCard.add(row);
        }
        add(distCard);

        // Tips harian statis berputar per hari
        int dayIdx = Math.floorMod(LocalDate.now(clock).getDayOfYear(), DAILY_TIPS.size());
        Div tipCard = PageCard.create();
        H2 tipTitle = new H2("Tips Pemilahan Hari Ini");
        tipTitle.addClassName("pp-h2");
        Paragraph tipBody = new Paragraph(DAILY_TIPS.get(dayIdx));
        tipBody.addClassName("pp-muted");
        tipCard.add(tipTitle, tipBody);
        add(tipCard);

        // 5 pindai terakhir
        Div recentCard = PageCard.create();
        Div recentHeader = new Div();
        recentHeader.addClassName("pp-row-between");
        H2 recentTitle = new H2("Pindai Terakhir");
        recentTitle.addClassName("pp-h2");
        RouterLink allHistoryLink = new RouterLink("Lihat semua riwayat", HistoryView.class);
        allHistoryLink.addClassName("pp-link");
        recentHeader.add(recentTitle, allHistoryLink);
        recentCard.add(recentHeader);

        List<Scan> recent = scanUseCase.history(current.getId(), null, SortOption.NEWEST).stream()
                .limit(5)
                .toList();

        if (recent.isEmpty()) {
            RouterLink startLink = new RouterLink("Pindai Sampah Pertama", ScanView.class);
            startLink.addClassName("pp-link");
            recentCard.add(new EmptyState(
                    "Belum Ada Riwayat",
                    presenter.emptyHistoryMessage(),
                    startLink
            ));
        } else {
            LocalDateTime now = LocalDateTime.now(clock);
            for (Scan scan : recent) {
                Div itemRow = new Div();
                itemRow.addClassName("pp-banner");
                Div left = new Div();
                String itemName = scan.getItems().isEmpty()
                        ? "Bukan sampah"
                        : scan.getItems().get(0).getLabel();
                H3 itemTitle = new H3(itemName);
                itemTitle.addClassName("pp-h3");
                Span timeSpan = new Span(presenter.formatRelativeTime(scan.getCreatedAt(), now)
                        + " | " + presenter.sourceLabel(scan.getSource()));
                timeSpan.addClassName("pp-small");
                left.add(itemTitle, timeSpan);

                Div right = new Div();
                right.addClassName("pp-row-wrap");
                if (!scan.getItems().isEmpty()) {
                    ScanItem first = scan.getItems().get(0);
                    right.add(new CategoryBadge(first.effectiveCategory()));
                    Span conf = new Span(presenter.formatConfidenceWithLabel(first.getConfidence()));
                    conf.addClassName("pp-small");
                    right.add(conf);
                }
                itemRow.add(left, right);
                recentCard.add(itemRow);
            }
        }
        add(recentCard);
    }

    private static String resolveTopCategory(WasteStats stats) {
        if (stats.totalItems() == 0) {
            return "-";
        }
        return stats.byCategory().entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .filter(e -> e.getValue() > 0)
                .map(e -> e.getKey().getLabel())
                .orElse("-");
    }
}
