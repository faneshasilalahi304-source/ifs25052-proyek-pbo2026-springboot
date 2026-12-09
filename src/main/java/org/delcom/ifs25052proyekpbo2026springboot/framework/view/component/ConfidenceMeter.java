package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter.ScanPresenter;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ConfidenceBand;

/**
 * Indikator visual dan teks untuk tingkat keyakinan klasifikasi sampah.
 */
public class ConfidenceMeter extends Div {

    public ConfidenceMeter(double confidence, ScanPresenter presenter) {
        addClassName("pp-meter");

        int pct = (int) Math.max(0, Math.min(100, Math.round(confidence * 100.0)));
        ConfidenceBand band = ConfidenceBand.of(confidence);
        String bandCss = switch (band) {
            case HIGH -> "high";
            case MEDIUM -> "medium";
            case LOW -> "low";
        };

        Span text = new Span(presenter.formatConfidencePercent(confidence) + " · " + presenter.confidenceLabel(confidence));
        text.addClassName("pp-small");

        Div track = new Div();
        track.addClassName("pp-meter-track");
        track.getElement().setAttribute("role", "progressbar");
        track.getElement().setAttribute("aria-label", "Tingkat keyakinan klasifikasi");
        track.getElement().setAttribute("aria-valuemin", "0");
        track.getElement().setAttribute("aria-valuemax", "100");
        track.getElement().setAttribute("aria-valuenow", String.valueOf(pct));

        Div fill = new Div();
        fill.addClassName("pp-meter-fill");
        fill.addClassName("pp-meter-fill--" + bandCss);
        fill.getStyle().set("width", pct + "%");
        track.add(fill);

        add(text, track);
    }
}
