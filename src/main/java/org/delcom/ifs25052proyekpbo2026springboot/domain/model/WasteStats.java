package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;

import java.util.List;
import java.util.Map;

public record WasteStats(
        int totalScans,
        int totalItems,
        Map<WasteCategory, Integer> byCategory,
        int scansThisWeek,
        int correctedCount,
        double avgConfidence,
        List<String> topLabels
) {
}
