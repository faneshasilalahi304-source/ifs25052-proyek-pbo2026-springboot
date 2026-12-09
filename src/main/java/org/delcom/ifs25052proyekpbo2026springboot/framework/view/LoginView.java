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
 * Halaman masuk ({@code /login}).
 */
@Route("login")
@PageTitle("Masuk - PilahPintar")
public class LoginView extends Div implements BeforeEnterObserver {

    private final IUserRepository userRepository;

    public LoginView(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.userRepository = userRepository;
        ViewHelpers.configureMainRegion(this, "Halaman Masuk");
        addClassName("pp-auth-shell");

        Div card = new Div();
        card.addClassName("pp-auth-card");

        Div brand = new Div(ViewHelpers.brandLogoOnLight(), new Span("PilahPintar"));
        brand.addClassName("pp-auth-brand");

        H1 title = new H1("Masuk ke PilahPintar");
        title.addClassName("pp-h1");

        Paragraph subtitle = new Paragraph("Kenali jenis sampah dan langkah pembuangan yang aman.");
        subtitle.addClassName("pp-small");

        Div errorBox = new Div();
        errorBox.addClassName("pp-inline-error");
        errorBox.getElement().setAttribute("role", "alert");
        errorBox.setVisible(false);

        TextField usernameField = new TextField("Username");
        usernameField.setWidthFull();
        usernameField.setRequiredIndicatorVisible(true);
        ViewHelpers.setInnerInputId(usernameField, "login-username", "Username");

        PasswordField passwordField = new PasswordField("Kata Sandi");
        passwordField.setWidthFull();
        passwordField.setRequiredIndicatorVisible(true);
        passwordField.setRevealButtonVisible(true);
        ViewHelpers.setInnerInputId(passwordField, "login-password", "Kata Sandi");

        Button loginButton = new Button("Masuk");
        loginButton.setId("login-submit");
        loginButton.setWidthFull();
        loginButton.addClassName("pp-primary-btn");
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.setDisableOnClick(true);
        loginButton.addClickShortcut(Key.ENTER);
        loginButton.addClickListener(event -> {
            errorBox.setVisible(false);
            try {
                User user = authUseCase.login(usernameField.getValue(), passwordField.getValue());
                AuthSession.login(user);
                UI.getCurrent().navigate(DashboardView.class);
            } catch (ValidationException e) {
                loginButton.setEnabled(true);
                errorBox.setText(e.getMessage());
                errorBox.setVisible(true);
                ViewHelpers.showError(e.getMessage());
            }
        });

        RouterLink registerLink = new RouterLink("Belum punya akun? Daftar", RegisterView.class);
        registerLink.addClassName("pp-link");

        RouterLink guideLink = new RouterLink("Lihat Panduan Pilah tanpa masuk", GuideView.class);
        guideLink.addClassName("pp-link");

        card.add(brand, title, subtitle, errorBox, usernameField, passwordField, loginButton, registerLink, guideLink);
        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.resolveUser(userRepository).isPresent()) {
            event.forwardTo(DashboardView.class);
        }
    }
}
