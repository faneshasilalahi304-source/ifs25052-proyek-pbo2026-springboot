package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Halaman 404 ramah pengguna saat rute tidak ditemukan.
 */
@Route("not-found")
@PageTitle("Halaman Tidak Ditemukan - PilahPintar")
public class RouteNotFoundView extends Div implements HasErrorParameter<NotFoundException> {

    private final Paragraph detail = new Paragraph();

    public RouteNotFoundView() {
        ViewHelpers.configureMainRegion(this, "Halaman Tidak Ditemukan");
        addClassName("pp-auth-shell");

        Div card = new Div();
        card.addClassName("pp-auth-card");

        H1 title = new H1("Halaman Tidak Ditemukan");
        title.addClassName("pp-h1");

        detail.addClassName("pp-muted");
        detail.setText("Halaman yang kamu cari tidak tersedia.");

        RouterLink homeLink = new RouterLink("Kembali ke Beranda", DashboardView.class);
        homeLink.addClassName("pp-link");

        RouterLink loginLink = new RouterLink("Ke Halaman Masuk", LoginView.class);
        loginLink.addClassName("pp-link");

        card.add(title, detail, homeLink, loginLink);
        add(card);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        detail.setText("Rute \"" + event.getLocation().getPath() + "\" tidak ditemukan di PilahPintar.");
        return HttpServletResponse.SC_NOT_FOUND;
    }
}
