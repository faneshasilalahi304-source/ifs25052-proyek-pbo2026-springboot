package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionarySeed;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.ScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.UserSummary;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AdminStatsUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.UserUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.image.JavaImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.storage.FileStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AdminViewsTest {

    @TempDir
    Path tempDir;

    private UserRepository userRepository;
    private ScanRepository scanRepository;
    private DictionaryUseCase dictUseCase;
    private AdminStatsUseCase adminStatsUseCase;
    private UserUseCase userUseCase;
    private User regularUser;
    private User adminUser;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
        userRepository = new UserRepository();
        regularUser = userRepository.saveNew("sari", "hash", "Sari", Role.USER);
        adminUser = userRepository.saveNew("admin", "hash", "Administrator", Role.ADMIN);

        DictionaryRepository dictRepo = new DictionaryRepository();
        DictionarySeed.seedIfEmpty(dictRepo, clock);
        dictUseCase = new DictionaryUseCase(dictRepo, clock);

        scanRepository = new ScanRepository();
        var saved = scanRepository.saveNew(new ScanDraft(
                regularUser.getId(), "scans/secret.jpg", ScanSource.AI_VISION, ScanStatus.CLASSIFIED,
                null, List.of(new ScanDraft.DraftItem("Kardus", WasteCategory.ANORGANIK, null, 0.85, "Karton")),
                LocalDateTime.now(clock)));
        scanRepository.updateItemFeedback(saved.getId(), saved.getItems().get(0).getId(),
                org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus.CORRECTED,
                WasteCategory.RESIDU);

        adminStatsUseCase = new AdminStatsUseCase(userRepository, scanRepository);
        userUseCase = new UserUseCase(userRepository, scanRepository,
                new JavaImageProcessor(), new FileStorage(tempDir.toString()));

        ScanPresenter presenter = new ScanPresenter();
        KaribuTestSupport.setup(type -> {
            if (type == MainLayout.class) return new MainLayout(userRepository);
            if (type == LoginView.class) return new LoginView(new org.delcom.ifs25052proyekpbo2026springboot.usecase.AuthUseCase(userRepository), userRepository);
            if (type == AdminDashboardView.class) return new AdminDashboardView(userRepository, adminStatsUseCase, presenter);
            if (type == DictionaryAdminView.class) return new DictionaryAdminView(userRepository, dictUseCase);
            if (type == UsersView.class) return new UsersView(userUseCase, userRepository);
            return null;
        });
    }

    @AfterEach
    void tearDown() {
        AuthSession.logout();
        MockVaadin.tearDown();
    }

    @Test
    @SuppressWarnings("unchecked")
    void enforcesUserRoleDenialAndRendersAdminViewsWithoutExposingPrivateScans() {
        // USER ditolak pada /admin, /admin/dictionary, dan /users
        AuthSession.login(regularUser);

        BeforeEnterEvent denyAdmin = mock(BeforeEnterEvent.class);
        new AdminDashboardView(userRepository, adminStatsUseCase, new ScanPresenter()).beforeEnter(denyAdmin);
        verify(denyAdmin).forwardTo(DashboardView.class);

        BeforeEnterEvent denyDict = mock(BeforeEnterEvent.class);
        new DictionaryAdminView(userRepository, dictUseCase).beforeEnter(denyDict);
        verify(denyDict).forwardTo(DashboardView.class);

        BeforeEnterEvent denyUsers = mock(BeforeEnterEvent.class);
        new UsersView(userUseCase, userRepository).beforeEnter(denyUsers);
        verify(denyUsers).forwardTo(DashboardView.class);

        // ADMIN mengakses /admin
        AuthSession.login(adminUser);
        AdminDashboardView adminDash = new AdminDashboardView(userRepository, adminStatsUseCase, new ScanPresenter());
        UI.getCurrent().add(adminDash);
        adminDash.beforeEnter(mock(BeforeEnterEvent.class));
        assertTrue(adminDash.getElement().getTextRecursively().contains("Data belum cukup"));
        assertTrue(!adminDash.getElement().getTextRecursively().contains("scans/secret.jpg"));

        // ADMIN mengakses /users
        UI.getCurrent().removeAll();
        UsersView usersView = new UsersView(userUseCase, userRepository);
        UI.getCurrent().add(usersView);
        usersView.beforeEnter(mock(BeforeEnterEvent.class));
        Grid<UserSummary> usersGrid = _get(Grid.class);
        assertEquals(2, usersGrid.getListDataView().getItemCount());

        // ADMIN CRUD /admin/dictionary
        UI.getCurrent().removeAll();
        DictionaryAdminView dictAdmin = new DictionaryAdminView(userRepository, dictUseCase);
        UI.getCurrent().add(dictAdmin);
        dictAdmin.beforeEnter(mock(BeforeEnterEvent.class));
        Grid<DictionaryEntry> dictGrid = _get(Grid.class);
        assertEquals(20, dictGrid.getListDataView().getItemCount());
        int totalBefore = dictUseCase.search("", null, 500).size();

        _click(_get(Button.class, s -> s.withText("Tambah Entri")));
        Dialog addDialog = _get(Dialog.class);
        _setValue(_get(addDialog, TextField.class, s -> s.withLabel("Nama Benda")), "Tutup Botol HDPE");
        _click(_get(addDialog, Button.class, s -> s.withText("Simpan")));
        assertEquals(totalBefore + 1, dictUseCase.search("", null, 500).size());

        _setValue(_get(TextField.class, s -> s.withLabel("Cari entri kamus")), "Tutup Botol HDPE");
        assertTrue(dictGrid.getListDataView().getItems().anyMatch(entry -> "Tutup Botol HDPE".equals(entry.getName())));
    }
}
