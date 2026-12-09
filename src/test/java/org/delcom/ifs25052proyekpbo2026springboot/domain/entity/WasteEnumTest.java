package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WasteEnumTest {

    @Test
    void categoriesAndSubCategoriesExposeMetadata() {
        for (WasteCategory category : WasteCategory.values()) {
            assertFalse(category.getLabel().isBlank());
            assertFalse(category.getDescription().isBlank());
        }
        for (WasteSubCategory sub : WasteSubCategory.values()) {
            assertNotNull(sub.parent());
            assertFalse(sub.getLabel().isBlank());
        }
        assertTrue(WasteSubCategory.PLASTIK.isRecyclable());
        assertFalse(WasteSubCategory.BATERAI.isRecyclable());
        assertEquals(WasteCategory.B3, WasteSubCategory.BATERAI.parent());
    }

    @Test
    void confidenceBandBoundariesAndSourceHelpers() {
        assertEquals(ConfidenceBand.HIGH, ConfidenceBand.of(0.80));
        assertEquals(ConfidenceBand.HIGH, ConfidenceBand.of(0.95));
        assertEquals(ConfidenceBand.MEDIUM, ConfidenceBand.of(0.799));
        assertEquals(ConfidenceBand.MEDIUM, ConfidenceBand.of(0.60));
        assertEquals(ConfidenceBand.LOW, ConfidenceBand.of(0.599));
        assertEquals(ConfidenceBand.LOW, ConfidenceBand.of(0.0));

        assertTrue(ScanSource.AI_VISION.isAi());
        assertTrue(ScanSource.AI_TEXT.isAi());
        assertFalse(ScanSource.DICTIONARY.isAi());
        assertFalse(ScanSource.MANUAL.isAi());

        assertEquals(4, ImageQuality.values().length);
        assertEquals(2, ScanStatus.values().length);
        assertEquals(3, FeedbackStatus.values().length);
    }
}
