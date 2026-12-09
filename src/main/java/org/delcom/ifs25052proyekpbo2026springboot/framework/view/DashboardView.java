package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;

/**
 * Halaman beranda pengguna ({@code /}).
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Beranda - PilahPintar")
public class DashboardView extends Div {

    public DashboardView() {
        ViewHelpers.configureMainRegion(this, "Beranda PilahPintar");
        addClassNames("pp-page");

        User current = AuthSession.getUser().orElse(null);
        String greeting = current != null ? "Halo, " + current.getFullName() + "!" : "Halo!";

        add(new PageHeader(greeting, "Siap memilah sampah dengan benar hari ini?"));

        Div card = PageCard.create();
        Paragraph info = new Paragraph("Ringkasan statistik dan fitur pindai akan tampil di sini.");
        info.addClassName("pp-muted");
        RouterLink profileLink = new RouterLink("Kelola Profil", ProfileView.class);
        profileLink.addClassName("pp-link");
        card.add(info, profileLink);
        add(card);
    }
}
