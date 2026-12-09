package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;

public record ClassifiedItem(
        String label,
        WasteCategory category,
        WasteSubCategory subCategory,
        double confidence,
        String reason
) {
}
