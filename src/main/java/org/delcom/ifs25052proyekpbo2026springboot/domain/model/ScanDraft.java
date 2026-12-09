package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;

import java.time.LocalDateTime;
import java.util.List;

public record ScanDraft(
        int userId,
        String imagePath,
        ScanSource source,
        ScanStatus status,
        String note,
        List<DraftItem> items,
        LocalDateTime createdAt
) {
    public record DraftItem(
            String label,
            WasteCategory category,
            WasteSubCategory subCategory,
            double confidence,
            String reason
    ) {
    }
}
