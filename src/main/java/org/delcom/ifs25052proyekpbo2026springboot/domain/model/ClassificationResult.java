package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;

import java.util.List;

public record ClassificationResult(
        boolean isWaste,
        ImageQuality imageQuality,
        List<ClassifiedItem> items,
        ScanSource source
) {
}
