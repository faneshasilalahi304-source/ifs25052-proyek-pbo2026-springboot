package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.NotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.ai.DisabledWasteClassifier;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.image.JavaImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.ScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.storage.FileStorage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AuthUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.DictionaryUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.ScanUseCase;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.UserUseCase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthAndGuardsViewTest {

    @TempDir
    Path tempDir;

    private UserRepository userRepository;
    private AuthUseCase authUseCase;
    private UserUseCase userUseCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
        userRepository = new UserRepository();
        authUseCase = new AuthUseCase(userRepository);
        ScanRepository scanRepo = new ScanRepository();
        JavaImageProcessor imgProc = new JavaImageProcessor();
        FileStorage storage = new FileStorage(tempDir.toString());
        userUseCase = new UserUseCase(userRepository, scanRepo, imgProc, storage);
        DictionaryUseCase dictUseCase = new DictionaryUseCase(new DictionaryRepository(), clock);
        ScanUseCase scanUseCase = new ScanUseCase(scanRepo, dictUseCase, new DisabledWasteClassifier(),
                imgProc, storage, clock, 20);
        ScanPresenter presenter = new ScanPresenter();

        KaribuTestSupport.setup(type -> {
            if (type == MainLayout.class) return new MainLayout(userRepository);
            if (type == LoginView.class) return new LoginView(authUseCase, userRepository);
            if (type == RegisterView.class) return new RegisterView(authUseCase, userRepository);
            if (type == DashboardView.class) return new DashboardView(scanUseCase, presenter, clock);
            if (type == ProfileView.class) return new ProfileView(userUseCase);
            return null;
        });
    }

    @AfterEach
    void tearDown() {
        AuthSession.logout();
        MockVaadin.tearDown();
    }

    @Test
    void loginRegisterProfileAndRouteGuardsWork() {
        // Guard MainLayout saat belum login -> LoginView
        MainLayout mainLayout = new MainLayout(userRepository);
        BeforeEnterEvent anonEvent = mock(BeforeEnterEvent.class);
        mainLayout.beforeEnter(anonEvent);
        verify(anonEvent).forwardTo(LoginView.class);

        // Register flow -> redirect otomatis ke DashboardView
        UI.getCurrent().navigate(RegisterView.class);
        _setValue(_get(TextField.class, s -> s.withLabel("Nama Lengkap")), "Sari");
        _setValue(_get(TextField.class, s -> s.withLabel("Username")), "sari123");
        _setValue(_get(PasswordField.class, s -> s.withId("register-password-field")), "rahasia123");
        _click(_get(Button.class, s -> s.withId("register-submit")));
        assertTrue(AuthSession.getUser().isPresent());
        assertEquals("sari123", AuthSession.getUser().get().getUsername());

        // Guard LoginView & RegisterView saat sudah login -> DashboardView
        BeforeEnterEvent loggedInLogin = mock(BeforeEnterEvent.class);
        new LoginView(authUseCase, userRepository).beforeEnter(loggedInLogin);
        verify(loggedInLogin).forwardTo(DashboardView.class);

        BeforeEnterEvent loggedInReg = mock(BeforeEnterEvent.class);
        new RegisterView(authUseCase, userRepository).beforeEnter(loggedInReg);
        verify(loggedInReg).forwardTo(DashboardView.class);

        // Logout lalu login via LoginView
        AuthSession.logout();
        UI.getCurrent().navigate(LoginView.class);

        _setValue(_get(TextField.class, s -> s.withId("login-username-field")), "sari123");
        _setValue(_get(PasswordField.class, s -> s.withId("login-password-field")), "salah");
        _click(_get(Button.class, s -> s.withId("login-submit")));
        assertTrue(AuthSession.getUser().isEmpty());

        _setValue(_get(PasswordField.class, s -> s.withId("login-password-field")), "rahasia123");
        _click(_get(Button.class, s -> s.withId("login-submit")));
        assertTrue(AuthSession.getUser().isPresent());

        // MainLayout drawer saat login USER vs ADMIN
        mainLayout.beforeEnter(mock(BeforeEnterEvent.class));
        AuthSession.login(new User(99, "admin", "hash", "Admin", Role.ADMIN, null));
        mainLayout.beforeEnter(mock(BeforeEnterEvent.class));

        // ProfileView update
        User sari = userRepository.findByUsername("sari123").orElseThrow();
        AuthSession.login(sari);
        UI.getCurrent().navigate(ProfileView.class);
        assertEquals("Profil Pengguna", _get(H1.class).getText());
        _setValue(_get(TextField.class, s -> s.withLabel("Nama Lengkap")), "Sari Wijaya");
        _click(_get(Button.class, s -> s.withText("Simpan Profil")));
        assertEquals("Sari Wijaya", AuthSession.getUser().orElseThrow().getFullName());

        // RouteNotFoundView returns 404
        RouteNotFoundView notFound = new RouteNotFoundView();
        BeforeEnterEvent nfEvent = mock(BeforeEnterEvent.class);
        when(nfEvent.getLocation()).thenReturn(new Location("halaman-tidak-ada"));
        int status = notFound.setErrorParameter(nfEvent, new com.vaadin.flow.router.ErrorParameter<>(
                NotFoundException.class, new NotFoundException()));
        assertEquals(HttpServletResponse.SC_NOT_FOUND, status);
        assertTrue(notFound.getElement().getTextRecursively().contains("halaman-tidak-ada"));
    }
}
