package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

public enum ConfidenceBand {
    HIGH,
    MEDIUM,
    LOW;

    public static ConfidenceBand of(double confidence) {
        if (confidence >= 0.80) {
            return HIGH;
        }
        if (confidence >= 0.60) {
            return MEDIUM;
        }
        return LOW;
    }
}
