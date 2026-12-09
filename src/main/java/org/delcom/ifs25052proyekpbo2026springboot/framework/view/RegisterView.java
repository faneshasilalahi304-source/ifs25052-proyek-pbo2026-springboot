package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.AuthUseCase;

/**
 * Halaman pendaftaran akun baru ({@code /register}).
 */
@Route("register")
@PageTitle("Daftar - PilahPintar")
public class RegisterView extends Div implements BeforeEnterObserver {

    private final IUserRepository userRepository;

    public RegisterView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;
        ViewHelpers.configureMainRegion(this, "Halaman Pendaftaran");
        addClassName("pp-auth-shell");

        Div card = new Div();
        card.addClassName("pp-auth-card");

        Div brand = new Div(ViewHelpers.brandLogoOnLight(), new Span("PilahPintar"));
        brand.addClassName("pp-auth-brand");

        H1 title = new H1("Buat Akun PilahPintar");
        title.addClassName("pp-h1");

        Paragraph subtitle = new Paragraph("Simpan riwayat pilah dan bantu evaluasi akurasi klasifikasi.");
        subtitle.addClassName("pp-small");

        Div errorBox = new Div();
        errorBox.addClassName("pp-inline-error");
        errorBox.getElement().setAttribute("role", "alert");
        errorBox.setVisible(false);

        TextField fullNameField = new TextField("Nama Lengkap");
        fullNameField.setWidthFull();
        fullNameField.setRequiredIndicatorVisible(true);
        ViewHelpers.setInnerInputId(fullNameField, "register-fullname", "Nama Lengkap");

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setHelperText("3-30 karakter: huruf kecil, angka, titik, atau garis bawah.");
        usernameField.setRequiredIndicatorVisible(true);
        ViewHelpers.setInnerInputId(usernameField, "register-username", "Username");

        PasswordField passwordField = new PasswordField("Kata Sandi (min. 4 karakter)");
        passwordField.setWidthFull();
        passwordField.setRequiredIndicatorVisible(true);
        passwordField.setRevealButtonVisible(true);
        passwordField.setValueChangeMode(ValueChangeMode.EAGER);
        ViewHelpers.setInnerInputId(passwordField, "register-password", "Kata Sandi");

        Div strengthWrap = new Div();
        strengthWrap.addClassName("pp-strength-wrap");
        Div strengthTrack = new Div();
        strengthTrack.addClassName("pp-strength-bar");
        Div strengthFill = new Div();
        strengthFill.addClassName("pp-strength-fill");
        strengthTrack.add(strengthFill);
        Span strengthLabel = new Span("Kekuatan: belum diisi");
        strengthWrap.add(strengthTrack, strengthLabel);

        passwordField.addValueChangeListener(ev -> updateStrength(ev.getValue(), strengthFill, strengthLabel));

        Button registerButton = new Button("Daftar");
        registerButton.setId("register-submit");
        registerButton.setWidthFull();
        registerButton.addClassName("pp-primary-btn");
        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.setDisableOnClick(true);
        registerButton.addClickShortcut(Key.ENTER);
        registerButton.addClickListener(event -> {
            errorBox.setVisible(false);
            try {
                User user = authUseCase.register(
                        usernameField.getValue(),
                        passwordField.getValue(),
                        fullNameField.getValue()
                );
                AuthSession.login(user);
                ViewHelpers.showSuccess("Pendaftaran berhasil! Selamat datang di PilahPintar.");
                UI.getCurrent().navigate(DashboardView.class);
            } catch (ValidationException e) {
                registerButton.setEnabled(true);
                errorBox.setText(e.getMessage());
                errorBox.setVisible(true);
                ViewHelpers.showError(e.getMessage());
            }
        });

        RouterLink loginLink = new RouterLink("Sudah punya akun? Masuk", LoginView.class);
        loginLink.addClassName("pp-link");

        RouterLink guideLink = new RouterLink("Lihat Panduan Pilah tanpa masuk", GuideView.class);
        guideLink.addClassName("pp-link");

        card.add(brand, title, subtitle, errorBox, fullNameField, usernameField, passwordField,
                strengthWrap, registerButton, loginLink, guideLink);
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.resolveUser(userRepository).isPresent()) {
            event.forwardTo(DashboardView.class);
        }
    }

    private static void updateStrength(String pw, Div fill, Span label) {
        if (pw == null || pw.isEmpty()) {
            fill.getStyle().set("width", "0%");
            label.setText("Kekuatan: belum diisi");
            return;
        }
        int score = 0;
        if (pw.length() >= 8) {
            score++;
        }
        if (pw.chars().anyMatch(Character::isDigit)) {
            score++;
        }
        if (pw.chars().anyMatch(Character::isUpperCase)) {
            score++;
        }
        if (pw.length() >= 10 && score >= 2) {
            fill.getStyle().set("width", "100%").set("background", "#15803D");
            label.setText("Kekuatan: kuat");
        } else if (pw.length() >= 6 && score >= 1) {
            fill.getStyle().set("width", "66%").set("background", "#A16207");
            label.setText("Kekuatan: sedang");
        } else {
            fill.getStyle().set("width", "33%").set("background", "#B91C1C");
            label.setText("Kekuatan: lemah");
        }
    }
}
