package org.delcom.ifs25052proyekpbo2026springboot.framework.view.component;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Span;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.framework.view.ViewHelpers;

/**
 * Badge kategori sampah yang selalu menampilkan warna, ikon, dan teks bersamaan.
 */
public class CategoryBadge extends Span {

    public CategoryBadge(WasteCategory category) {
        addClassName("pp-badge");
        addClassName("pp-badge--" + ViewHelpers.categoryCssSuffix(category));

        Component icon = ViewHelpers.categoryIconComponent(category);
        String text = category != null ? category.getLabel() : "-";
        Span label = new Span(text);
        add(icon, label);
    }
}
