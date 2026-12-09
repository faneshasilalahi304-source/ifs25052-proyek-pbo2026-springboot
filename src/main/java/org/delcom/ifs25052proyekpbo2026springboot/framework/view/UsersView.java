package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.UserSummary;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.component.PageHeader;
import org.delcom.ifs25052proyekpbo2026springboot.usecase.UserUseCase;

import java.util.Optional;

/**
 * Halaman khusus ADMIN ({@code /users}) untuk melihat daftar pengguna dan jumlah pindai,
 * tanpa akses ke foto atau isi pindai pengguna lain.
 */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Daftar Pengguna - PilahPintar")
public class UsersView extends Div implements BeforeEnterObserver {

    private final IUserRepository userRepository;
    private final UserUseCase userUseCase;

    public UsersView(UserUseCase userUseCase, IUserRepository userRepository) {
        this.userUseCase = userUseCase;
        this.userRepository = userRepository;
        ViewHelpers.configureMainRegion(this, "Daftar Pengguna");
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
        RouterLink adminLink = new RouterLink("Dashboard Admin", AdminDashboardView.class);
        adminLink.addClassName("pp-link");
        RouterLink dictLink = new RouterLink("Kelola Kamus", DictionaryAdminView.class);
        dictLink.addClassName("pp-link");

        add(new PageHeader(
                "Daftar Pengguna",
                "Ringkasan pengguna terdaftar dan jumlah pemindaian.",
                adminLink, dictLink
        ));

        Div card = PageCard.create();
        Grid<UserSummary> grid = new Grid<>(UserSummary.class, false);
        grid.setAllRowsVisible(true);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES);
        grid.getElement().setAttribute("aria-label", "Tabel pengguna terdaftar");

        grid.addComponentColumn(summary -> {
            User user = summary.user();
            if (user.getPhotoPath() == null || user.getPhotoPath().isBlank()) {
                return new Span("-");
            }
            String imageUrl = "/uploads/" + user.getPhotoPath();
            Image img = new Image(imageUrl, "Foto " + user.getFullName());
            img.addClassName("pp-avatar-sm");
            img.getElement().setAttribute("width", "36");
            img.getElement().setAttribute("height", "36");
            img.getElement().setAttribute("loading", "lazy");
            img.getElement().setAttribute("decoding", "async");

            Button previewBtn = new Button(img, e -> ImagePreviewDialog.open(imageUrl, user.getFullName()));
            previewBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            previewBtn.getElement().setAttribute("aria-label", "Perbesar foto profil " + user.getFullName());
            return previewBtn;
        }).setHeader("Foto").setWidth("80px").setFlexGrow(0);

        grid.addColumn(s -> s.user().getId()).setHeader("ID").setWidth("80px").setFlexGrow(0).setSortable(true);
        grid.addColumn(s -> s.user().getUsername()).setHeader("Username").setSortable(true);
        grid.addColumn(s -> s.user().getFullName()).setHeader("Nama Lengkap").setSortable(true);
        grid.addColumn(s -> s.user().getRole().name()).setHeader("Peran").setWidth("110px").setFlexGrow(0);
        grid.addColumn(UserSummary::scanCount).setHeader("Jumlah Pindai").setWidth("140px").setFlexGrow(0).setSortable(true);

        grid.setItems(userUseCase.listUserSummaries(admin));
        card.add(grid);
        add(card);
    }
}
