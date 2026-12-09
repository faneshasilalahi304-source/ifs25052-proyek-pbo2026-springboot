package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;

/**
 * Kartu metrik ringkas dengan label, nilai utama, dan keterangan singkat.
 */
public class StatCard extends Div {

    public StatCard(String label, String value, String hint) {
        addClassName("pp-stat-card");
        Span labelSpan = new Span(label);
        labelSpan.addClassName("pp-small");

        Span valueSpan = new Span(value);
        valueSpan.addClassName("pp-stat-value");

        add(labelSpan, valueSpan);
        if (hint != null && !hint.isBlank()) {
            Span hintSpan = new Span(hint);
            hintSpan.addClassName("pp-small");
            add(hintSpan);
        }
    }
}
