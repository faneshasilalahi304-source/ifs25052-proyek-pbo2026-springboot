package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;

import java.util.Locale;

/**
 * Utilitas ringan bersama untuk komponen dan view PilahPintar.
 */
public final class ViewHelpers {

    private static final String BRAND_SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 32 32\" width=\"24\" height=\"24\" aria-hidden=\"true\" focusable=\"false\">"
            + "<rect width=\"32\" height=\"32\" rx=\"8\" fill=\"#FFFFFF\" fill-opacity=\"0.18\"/>"
            + "<path d=\"M23 9C16 9 10 13.5 9.5 20.5c2-2 5-3.5 8-4-2.5 2-4.5 4.5-5.5 7 5.5.5 11-4 11-12V9z\" fill=\"#FFFFFF\"/>"
            + "</svg>";

    private static final String BRAND_DARK_SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 32 32\" width=\"24\" height=\"24\" aria-hidden=\"true\" focusable=\"false\">"
            + "<rect width=\"32\" height=\"32\" rx=\"8\" fill=\"#0F766E\"/>"
            + "<path d=\"M23 9C16 9 10 13.5 9.5 20.5c2-2 5-3.5 8-4-2.5 2-4.5 4.5-5.5 7 5.5.5 11-4 11-12V9z\" fill=\"#FFFFFF\"/>"
            + "</svg>";

    private ViewHelpers() {
    }

    public static void setInnerInputId(Component field, String id, String ariaLabel) {
        field.setId(id + "-field");
        field.addAttachListener(e -> field.getElement().executeJs(
                "const input = this.inputElement || this.querySelector('input');"
                        + "if (input) { input.id = $0; input.name = $0; input.setAttribute('aria-label', $1); }",
                id, ariaLabel
        ));
    }

    public static void configureMainRegion(Component view, String ariaLabel) {
        view.getElement().setAttribute("role", "main");
        view.getElement().setAttribute("aria-label", ariaLabel);
        view.setId("main-content");
        view.getElement().setAttribute("tabindex", "-1");
    }

    public static Html brandLogoOnDark() {
        return new Html(BRAND_SVG);
    }

    public static Html brandLogoOnLight() {
        return new Html(BRAND_DARK_SVG);
    }

    public static void showSuccess(String message) {
        Notification notification = Notification.show(message, 3000, Notification.Position.TOP_CENTER);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    public static void showError(String message) {
        Notification notification = Notification.show(message, 5000, Notification.Position.TOP_CENTER);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static String categoryCssSuffix(WasteCategory category) {
        if (category == null) {
            return "residu";
        }
        return category.name().toLowerCase(Locale.ROOT);
    }

    public static VaadinIcon categoryIcon(WasteCategory category) {
        if (category == null) {
            return VaadinIcon.TRASH;
        }
        return switch (category) {
            case ORGANIK -> VaadinIcon.DROP;
            case ANORGANIK -> VaadinIcon.RECYCLE;
            case B3 -> VaadinIcon.WARNING;
            case RESIDU -> VaadinIcon.TRASH;
        };
    }

    public static Component categoryIconComponent(WasteCategory category) {
        if (category == WasteCategory.ORGANIK) {
            return new Html("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 24 24\" width=\"16\" height=\"16\" fill=\"currentColor\" aria-hidden=\"true\" focusable=\"false\">"
                    + "<path d=\"M17 8C8 10 5.9 16.17 3.82 21.34L5.71 22l1-2.3A4.49 4.49 0 0 0 8 20C19 20 22 3 22 3c-1 2-8 2.25-13 3.25S2 11.5 2 13.5s1.75 3.75 1.75 3.75C7 8 17 8 17 8z\"/>"
                    + "</svg>");
        }
        var icon = categoryIcon(category).create();
        icon.setSize("16px");
        icon.getElement().setAttribute("aria-hidden", "true");
        return icon;
    }

    public static String binColorHex(WasteCategory category) {
        if (category == null) {
            return "#57534E";
        }
        return switch (category) {
            case ORGANIK -> "#4D7C0F";
            case ANORGANIK -> "#A16207";
            case B3 -> "#B91C1C";
            case RESIDU -> "#57534E";
        };
    }
}
