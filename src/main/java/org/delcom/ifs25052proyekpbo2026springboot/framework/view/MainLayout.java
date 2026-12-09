package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.contextmenu.SubMenu;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.menubar.MenuBarVariant;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.framework.auth.AuthSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Kerangka navigasi utama (header, drawer, bottom nav mobile) serta guard autentikasi.
 */
public class MainLayout extends AppLayout implements BeforeEnterObserver, AfterNavigationObserver {

    private final IUserRepository userRepository;
    private final Div headerRight = new Div();
    private final Div drawerMenu = new Div();
    private final Div bottomNav = new Div();
    private final List<NavEntry> navEntries = new ArrayList<>();

    public MainLayout(IUserRepository userRepository) {
        this.userRepository = userRepository;
        addClassName("pp-app-layout");
        setPrimarySection(Section.DRAWER);

        Anchor skipLink = new Anchor("#main-content", "Lewati ke konten");
        skipLink.addClassName("pp-skip-link");

        DrawerToggle toggle = new DrawerToggle();
        toggle.addClassName("pp-navbar-toggle");
        toggle.setAriaLabel("Buka atau tutup menu navigasi");

        RouterLink brand = new RouterLink();
        brand.setRoute(DashboardView.class);
        brand.addClassName("pp-brand-link");
        brand.add(ViewHelpers.brandLogoOnDark(), new Span("PilahPintar"));

        Div navbar = new Div(skipLink, toggle, brand, headerRight);
        navbar.addClassName("pp-navbar");
        navbar.getElement().setAttribute("role", "banner");
        addToNavbar(navbar);

        drawerMenu.addClassName("pp-drawer");
        drawerMenu.getElement().setAttribute("role", "navigation");
        drawerMenu.getElement().setAttribute("aria-label", "Navigasi utama");
        addToDrawer(drawerMenu);

        bottomNav.addClassName("pp-bottom-nav");
        bottomNav.getElement().setAttribute("role", "navigation");
        bottomNav.getElement().setAttribute("aria-label", "Navigasi cepat");
        addToNavbar(true, bottomNav);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> current = AuthSession.resolveUser(userRepository);
        if (current.isEmpty()) {
            event.forwardTo(LoginView.class);
            return;
        }
        rebuildNavigation(current.get());
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        String activePath = event.getLocation().getPath();
        for (NavEntry entry : navEntries) {
            boolean active = entry.matches(activePath);
            if (active) {
                entry.link.getElement().setAttribute("aria-current", "page");
            } else {
                entry.link.getElement().removeAttribute("aria-current");
            }
        }
    }

    private void rebuildNavigation(User user) {
        headerRight.removeAll();
        drawerMenu.removeAll();
        bottomNav.removeAll();
        navEntries.clear();

        Span menuTitle = new Span("Menu Utama");
        menuTitle.addClassName("pp-drawer-section");
        drawerMenu.add(menuTitle);

        drawerMenu.add(createNavLink("Beranda", VaadinIcon.HOME, DashboardView.class, "pp-nav-link", ""));
        drawerMenu.add(createNavLink("Pindai", VaadinIcon.CAMERA, ScanView.class, "pp-nav-link", "scan"));
        drawerMenu.add(createNavLink("Riwayat", VaadinIcon.CLOCK, HistoryView.class, "pp-nav-link", "history"));
        drawerMenu.add(createNavLink("Kamus Sampah", VaadinIcon.BOOK, DictionaryView.class, "pp-nav-link", "dictionary"));
        drawerMenu.add(createNavLink("Panduan Pilah", VaadinIcon.OPEN_BOOK, GuideView.class, "pp-nav-link", "guide"));
        drawerMenu.add(createNavLink("Profil", VaadinIcon.USER, ProfileView.class, "pp-nav-link", "profile"));

        if (user.isAdmin()) {
            Span adminSection = new Span("Admin");
            adminSection.addClassName("pp-drawer-section");
            drawerMenu.add(adminSection);
            drawerMenu.add(createNavLink("Dashboard Admin", VaadinIcon.DASHBOARD, AdminDashboardView.class, "pp-nav-link", "admin"));
            drawerMenu.add(createNavLink("Kelola Kamus", VaadinIcon.EDIT, DictionaryAdminView.class, "pp-nav-link", "admin/dictionary"));
            drawerMenu.add(createNavLink("Daftar Pengguna", VaadinIcon.USERS, UsersView.class, "pp-nav-link", "users"));
        }

        bottomNav.add(createBottomLink("Beranda", VaadinIcon.HOME, DashboardView.class, false, ""));
        bottomNav.add(createBottomLink("Pindai", VaadinIcon.CAMERA, ScanView.class, true, "scan"));
        bottomNav.add(createBottomLink("Riwayat", VaadinIcon.CLOCK, HistoryView.class, false, "history"));
        bottomNav.add(createBottomLink("Profil", VaadinIcon.USER, ProfileView.class, false, "profile"));

        headerRight.add(buildAvatarMenu(user));
    }

    private RouterLink createNavLink(
            String label,
            VaadinIcon vaadinIcon,
            Class<? extends Component> target,
            String cssClass,
            String... matchPrefixes
    ) {
        Icon icon = vaadinIcon.create();
        icon.setSize("18px");
        icon.getElement().setAttribute("aria-hidden", "true");

        RouterLink link = new RouterLink();
        link.setRoute(target);
        link.addClassName(cssClass);
        link.add(icon, new Span(label));
        navEntries.add(new NavEntry(link, matchPrefixes));
        return link;
    }

    private RouterLink createBottomLink(
            String label,
            VaadinIcon vaadinIcon,
            Class<? extends Component> target,
            boolean prominent,
            String... matchPrefixes
    ) {
        Icon icon = vaadinIcon.create();
        icon.setSize("20px");
        icon.getElement().setAttribute("aria-hidden", "true");

        RouterLink link = new RouterLink();
        link.setRoute(target);
        link.addClassName("pp-bottom-nav-link");
        if (prominent) {
            link.addClassName("pp-bottom-nav-primary");
        }
        link.add(icon, new Span(label));
        navEntries.add(new NavEntry(link, matchPrefixes));
        return link;
    }

    private MenuBar buildAvatarMenu(User user) {
        Avatar avatar = new Avatar(user.getFullName());
        if (user.getPhotoPath() != null && !user.getPhotoPath().isBlank()) {
            avatar.setImage("/uploads/" + user.getPhotoPath());
        }

        Span nameLabel = new Span(user.getFullName());
        nameLabel.addClassName("pp-avatar-name");

        Icon caret = VaadinIcon.CHEVRON_DOWN_SMALL.create();
        caret.setSize("14px");
        caret.getElement().setAttribute("aria-hidden", "true");

        Div trigger = new Div(avatar, nameLabel, caret);
        trigger.addClassName("pp-avatar-trigger");

        MenuBar menuBar = new MenuBar();
        menuBar.getElement().setAttribute("aria-label", "Menu akun");
        menuBar.addThemeVariants(MenuBarVariant.LUMO_TERTIARY_INLINE);

        MenuItem rootItem = menuBar.addItem(trigger);
        rootItem.getElement().setAttribute("aria-label", "Menu akun " + user.getFullName());
        SubMenu subMenu = rootItem.getSubMenu();

        subMenu.addItem("Profil", e -> UI.getCurrent().navigate(ProfileView.class));
        subMenu.addItem("Keluar", e -> {
            AuthSession.logout();
            UI.getCurrent().navigate(LoginView.class);
        });
        return menuBar;
    }

    private record NavEntry(RouterLink link, String[] prefixes) {
        boolean matches(String path) {
            String cleaned = path == null ? "" : path.trim();
            for (String prefix : prefixes) {
                if (prefix.isEmpty() && cleaned.isEmpty()) {
                    return true;
                }
                if (!prefix.isEmpty() && cleaned.equals(prefix)) {
                    return true;
                }
            }
            return false;
        }
    }
}
