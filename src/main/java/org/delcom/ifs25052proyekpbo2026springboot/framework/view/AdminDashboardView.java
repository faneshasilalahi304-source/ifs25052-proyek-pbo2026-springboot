package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.FeedbackRecord;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.GlobalStats;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.CategoryBadge;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.EmptyState;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.StatCard;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AdminStatsUseCase;

import java.util.List;
import java.util.Optional;

/**
 * Dashboard global khusus ADMIN ({@code /admin}): statistik agregat, akurasi AI,
 * dan daftar koreksi anonim tanpa identitas atau foto pengguna.
 */
@Route(value = "admin", layout = MainLayout.class)
@PageTitle("Dashboard Admin - PilahPintar")
public class AdminDashboardView extends Div implements BeforeEnterObserver {

    private final IUserRepository userRepository;
    private final AdminStatsUseCase adminStatsUseCase;
    private final ScanPresenter presenter;

    public AdminDashboardView(
            IUserRepository userRepository,
            AdminStatsUseCase adminStatsUseCase,
            ScanPresenter presenter
    ) {
        this.userRepository = userRepository;
        this.adminStatsUseCase = adminStatsUseCase;
        this.presenter = presenter;

        ViewHelpers.configureMainRegion(this, "Dashboard Admin");
        addClassNames("pp-page");
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.resolveUser(userRepository);
        if (current.isEmpty() || !current.get().isAdmin()) {
            event.forwardTo(DashboardView.class);
            return;
        }
        renderContent(current.get());
    }

    private void renderContent(User admin) {
        removeAll();
        RouterLink dictLink = new RouterLink("Kelola Kamus", DictionaryAdminView.class);
        dictLink.addClassName("pp-link");
        RouterLink usersLink = new RouterLink("Daftar Pengguna", UsersView.class);
        usersLink.addClassName("pp-link");

        add(new PageHeader(
                "Dashboard Admin",
                "Ringkasan pemilahan global dan akurasi umpan balik AI (tanpa data pribadi pindai).",
                dictLink, usersLink
        ));

        GlobalStats stats = adminStatsUseCase.globalStats(admin);
        int totalFeedback = stats.confirmed() + stats.corrected();
        String accuracyValue = stats.accuracy() == null
                ? "-"
                : Math.round(stats.accuracy() * 100.0) + "%";
        String accuracyHint;
        if (totalFeedback == 0) {
            accuracyHint = "Belum ada umpan balik AI";
        } else if (totalFeedback < 50) {
            accuracyHint = "Data belum cukup (" + totalFeedback + "/50 umpan balik)";
        } else {
            accuracyHint = "Dari " + totalFeedback + " umpan balik AI";
        }

        Div statsGrid = new Div();
        statsGrid.addClassName("pp-stats-grid");
        statsGrid.add(
                new StatCard("Pengguna", String.valueOf(stats.users()), "Akun terdaftar"),
                new StatCard("Total Pindai", String.valueOf(stats.scans()), stats.items() + " benda tercatat"),
                new StatCard("Akurasi AI", accuracyValue, accuracyHint),
                new StatCard("Dikoreksi", String.valueOf(stats.corrected()), stats.confirmed() + " dikonfirmasi benar")
        );
        add(statsGrid);

        Div distCard = PageCard.create();
        H2 distTitle = new H2("Distribusi Kategori Global");
        distTitle.addClassName("pp-h2");
        distCard.add(distTitle);

        int totalItems = Math.max(1, stats.items());
        for (WasteCategory cat : WasteCategory.values()) {
            int count = stats.byCategory().getOrDefault(cat, 0);
            int pct = stats.items() == 0 ? 0 : (int) Math.round((count * 100.0) / totalItems);

            Div row = new Div();
            row.addClassName("pp-bar-row");
            Div meta = new Div();
            meta.addClassName("pp-bar-meta");
            Span countSpan = new Span(count + " benda (" + pct + "%)");
            countSpan.addClassName("pp-small");
            meta.add(new CategoryBadge(cat), countSpan);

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

        Div corrCard = PageCard.create();
        H2 corrTitle = new H2("Dikoreksi Pengguna (Anonim)");
        corrTitle.addClassName("pp-h2");
        corrCard.add(corrTitle);

        List<FeedbackRecord> corrections = adminStatsUseCase.recentCorrections(admin, 20);
        if (corrections.isEmpty()) {
            corrCard.add(new EmptyState("Belum Ada Koreksi", "Belum ada hasil AI yang dikoreksi pengguna."));
        } else {
            Grid<FeedbackRecord> grid = new Grid<>(FeedbackRecord.class, false);
            grid.setAllRowsVisible(true);
            grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
            grid.getElement().setAttribute("aria-label", "Daftar koreksi pengguna anonim");
            grid.addColumn(FeedbackRecord::label).setHeader("Nama Benda").setAutoWidth(true);
            grid.addColumn(r -> r.category().getLabel()).setHeader("Kategori Awal").setAutoWidth(true);
            grid.addColumn(r -> r.correctedCategory().getLabel()).setHeader("Koreksi").setAutoWidth(true);
            grid.addColumn(r -> presenter.formatConfidencePercent(r.confidence())).setHeader("Keyakinan").setAutoWidth(true);
            grid.addColumn(r -> presenter.formatDateTime(r.createdAt())).setHeader("Waktu").setAutoWidth(true);
            grid.setItems(corrections);
            corrCard.add(grid);
        }
        add(corrCard);
    }
}
