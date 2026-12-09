package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import java.util.List;

public record DisposalGuide(
        String binColorName,
        List<String> preparationSteps,
        List<String> disposalSteps,
        List<String> warnings,
        String dropOffHint
) {
}
