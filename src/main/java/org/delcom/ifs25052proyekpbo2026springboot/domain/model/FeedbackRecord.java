package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;

import java.time.LocalDateTime;

public record FeedbackRecord(
        String label,
        WasteCategory category,
        WasteCategory correctedCategory,
        double confidence,
        LocalDateTime createdAt
) {
}
