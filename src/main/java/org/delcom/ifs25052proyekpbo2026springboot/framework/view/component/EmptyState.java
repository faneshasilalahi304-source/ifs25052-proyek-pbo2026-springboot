package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;

/**
 * Tampilan status kosong dengan ilustrasi SVG inline, judul, deskripsi, dan CTA opsional.
 */
public class EmptyState extends Div {

    private static final String EMPTY_SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 80 80\" width=\"64\" height=\"64\" aria-hidden=\"true\" focusable=\"false\">"
            + "<circle cx=\"40\" cy=\"40\" r=\"36\" fill=\"#F0FDFA\" stroke=\"#99F6E4\" stroke-width=\"2\"/>"
            + "<path d=\"M28 30h24l-2 26H30l-2-26z\" fill=\"#FFFFFF\" stroke=\"#0F766E\" stroke-width=\"2.5\" stroke-linejoin=\"round\"/>"
            + "<path d=\"M24 30h32M35 24h10\" stroke=\"#0F766E\" stroke-width=\"2.5\" stroke-linecap=\"round\"/>"
            + "</svg>";

    public EmptyState(String title, String description, Component... actions) {
        addClassName("pp-empty-state");
        add(new Html(EMPTY_SVG));

        H2 heading = new H2(title);
        heading.addClassName("pp-h2");
        add(heading);

        if (description != null && !description.isBlank()) {
            Paragraph desc = new Paragraph(description);
            desc.addClassName("pp-muted");
            add(desc);
        }

        if (actions != null && actions.length > 0) {
            Div ctaRow = new Div(actions);
            ctaRow.addClassName("pp-row-wrap");
            add(ctaRow);
        }
    }
}
