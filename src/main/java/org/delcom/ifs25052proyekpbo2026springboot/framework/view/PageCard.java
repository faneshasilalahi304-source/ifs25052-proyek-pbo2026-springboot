package org.delcom.ifs25052proyekpbo2026springboot.framework.view;

import com.vaadin.flow.component.html.Div;

/**
 * Pembungkus kartu standar dengan class CSS {@code pp-card}.
 */
public final class PageCard {

    private PageCard() {
    }

    public static Div create() {
        Div card = new Div();
        card.addClassName("pp-card");
        return card;
    }
}
