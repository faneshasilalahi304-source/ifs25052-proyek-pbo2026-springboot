package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;

import java.util.Map;

public record GlobalStats(
        int users,
        int scans,
        int items,
        Map<WasteCategory, Integer> byCategory,
        int confirmed,
        int corrected,
        Double accuracy
) {
}
