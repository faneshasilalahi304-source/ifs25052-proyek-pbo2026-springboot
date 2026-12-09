package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

public enum ScanSource {
    AI_VISION,
    AI_TEXT,
    DICTIONARY,
    MANUAL;

    public boolean isAi() {
        return this == AI_VISION || this == AI_TEXT;
    }
}
