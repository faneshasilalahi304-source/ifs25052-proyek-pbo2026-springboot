package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;

import java.time.LocalDate;

public record ScanFilter(WasteCategory category, LocalDate from, LocalDate to, boolean onlyUnsure) {
}
