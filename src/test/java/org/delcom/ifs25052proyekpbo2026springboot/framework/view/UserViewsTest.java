package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.details.Details;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.DisabledWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.image.JavaImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionarySeed;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.ScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserViewsTest {

    @TempDir
    Path tempDir;

    private Clock clock;
    private DictionaryUseCase dictUseCase;
    private ScanUseCase scanUseCase;
    private UserRepository userRepository;
    private ScanRepository scanRepository;
    private ScanPresenter presenter;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
        userRepository = new UserRepository();
        DictionaryRepository dictRepo = new DictionaryRepository();
        DictionarySeed.seedIfEmpty(dictRepo, clock);
        dictUseCase = new DictionaryUseCase(dictRepo, clock);
        scanRepository = new ScanRepository();
        scanUseCase = new ScanUseCase(
                scanRepository, dictUseCase, new DisabledWasteClassifier(),
                new JavaImageProcessor(), new FileStorage(tempDir.toString()), clock, 20);
        presenter = new ScanPresenter();

        KaribuTestSupport.setup(type -> {
            if (type == MainLayout.class) return new MainLayout(userRepository);
            if (type == LoginView.class) return new LoginView(new org.delcom.ifs25052proyekpbo2026springboot.usecase.AuthUseCase(userRepository), userRepository);
            if (type == DashboardView.class) return new DashboardView(scanUseCase, presenter, clock);
            if (type == HistoryView.class) return new HistoryView(scanUseCase, presenter, clock);
            if (type == DictionaryView.class) return new DictionaryView(dictUseCase);
            if (type == GuideView.class) return new GuideView(dictUseCase, userRepository);
            return null;
        });
        AuthSession.login(new User(1, "sari", "hash", "Sari", Role.USER, null));
    }

    @AfterEach
    void tearDown() {
        AuthSession.logout();
        MockVaadin.tearDown();
    }

    @Test
    void rendersDashboardHistoryDictionaryAndPublicGuide() {
        scanUseCase.saveManual(1, "Botol PET", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK);

        // DashboardView
        UI.getCurrent().navigate(DashboardView.class);
        assertTrue(_get(H1.class).getText().contains("Halo, Sari!"));

        // HistoryView: filter, detail, delete
        UI.getCurrent().navigate(HistoryView.class);
        assertEquals(1, _find(NativeButton.class).size());

        _click(_get(NativeButton.class));
        Dialog detailDialog = _get(Dialog.class);
        _click(_get(detailDialog, Button.class, s -> s.withText("Tutup")));

        _click(_get(Button.class, s -> s.withText("Hapus")));
        Dialog delDialog = _get(Dialog.class);
        _click(_get(delDialog, Button.class, s -> s.withText("Hapus")));
        assertTrue(scanRepository.findByUserId(1).isEmpty());

        // DictionaryView: search hit & empty state
        UI.getCurrent().navigate(DictionaryView.class);
        TextField dictSearch = _get(TextField.class, s -> s.withId("dictionary-search-field"));
        _setValue(dictSearch, "baterai");
        assertFalse(_find(Button.class, s -> s.withText("Lihat panduan")).isEmpty());

        _setValue(dictSearch, "xyzbendaaneh123");
        assertTrue(_find(Button.class, s -> s.withText("Lihat panduan")).isEmpty());

        // GuideView (public)
        AuthSession.logout();
        UI.getCurrent().navigate(GuideView.class);
        assertEquals("Panduan Pilah Sampah Rumah Tangga", _get(H1.class).getText());
        assertEquals(4, _find(Details.class).size());
        assertTrue(_find(Div.class).stream().anyMatch(d -> d.getClassNames().contains("pp-guide-grid")));
    }
}
