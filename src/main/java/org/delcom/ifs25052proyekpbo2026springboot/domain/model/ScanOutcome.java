package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;

public record ScanOutcome(Scan scan, int remainingQuota, ImageQuality imageQuality) {
}
