package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;

/**
 * Header halaman dengan satu heading {@code <h1>}, subjudul, dan aksi opsional.
 */
public class PageHeader extends Div {

    public PageHeader(String titleText, String subtitleText, Component... actions) {
        addClassName("pp-page-header");
        Div left = new Div();
        H1 title = new H1(titleText);
        title.addClassName("pp-h1");
        left.add(title);

        if (subtitleText != null && !subtitleText.isBlank()) {
            Paragraph sub = new Paragraph(subtitleText);
            sub.addClassName("pp-muted");
            left.add(sub);
        }
        add(left);

        if (actions != null && actions.length > 0) {
            Div right = new Div(actions);
            right.addClassName("pp-row-wrap");
            add(right);
        }
    }
}
