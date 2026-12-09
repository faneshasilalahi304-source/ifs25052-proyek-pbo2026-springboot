package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanAndItemTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 10, 0);

    @Test
    void scanItemLifecycleAndCautionRules() {
        ScanItem b3Low = new ScanItem(1, "  Baterai AA  ", WasteCategory.B3, WasteSubCategory.BATERAI,
                0.55, "Silinder logam kecil", FeedbackStatus.NONE, null);
        assertEquals(1, b3Low.getId());
        assertEquals("Baterai AA", b3Low.getLabel());
        assertEquals(WasteCategory.B3, b3Low.getCategory());
        assertEquals(WasteSubCategory.BATERAI, b3Low.getSubCategory());
        assertEquals(0.55, b3Low.getConfidence());
        assertEquals("Silinder logam kecil", b3Low.getReason());
        assertEquals(FeedbackStatus.NONE, b3Low.getFeedback());
        assertNull(b3Low.getCorrectedCategory());
        assertTrue(b3Low.needsCaution());
        assertEquals(WasteCategory.B3, b3Low.effectiveCategory());

        b3Low.correct(WasteCategory.ANORGANIK);
        assertEquals(FeedbackStatus.CORRECTED, b3Low.getFeedback());
        assertEquals(WasteCategory.ANORGANIK, b3Low.getCorrectedCategory());
        assertEquals(WasteCategory.ANORGANIK, b3Low.effectiveCategory());

        b3Low.confirm();
        assertEquals(FeedbackStatus.CONFIRMED, b3Low.getFeedback());
        assertNull(b3Low.getCorrectedCategory());
        assertEquals(WasteCategory.B3, b3Low.effectiveCategory());

        ScanItem b3High = new ScanItem(2, "Baterai", WasteCategory.B3, null, 0.85, null, FeedbackStatus.NONE, null);
        assertFalse(b3High.needsCaution());

        ScanItem nonB3Low = new ScanItem(3, "Plastik", WasteCategory.ANORGANIK, null, 0.40, null, FeedbackStatus.NONE, null);
        assertFalse(nonB3Low.needsCaution());
    }

    @Test
    void scanItemValidatesInvariants() {
        assertThrows(ValidationException.class, () -> new ScanItem(1, null, WasteCategory.ORGANIK, null, 0.9, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, " ", WasteCategory.ORGANIK, null, 0.9, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "a".repeat(61), WasteCategory.ORGANIK, null, 0.9, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", null, null, 0.9, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ORGANIK, WasteSubCategory.PLASTIK, 0.9, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, Double.NaN, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, -0.01, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 1.01, null, FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, null, 0.9, "r".repeat(201), FeedbackStatus.NONE, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, null, 0.9, null, null, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, null, 0.9, null, FeedbackStatus.NONE, WasteCategory.RESIDU));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, null, 0.9, null, FeedbackStatus.CORRECTED, null));
        assertThrows(ValidationException.class, () -> new ScanItem(1, "Botol", WasteCategory.ANORGANIK, null, 0.9, null, FeedbackStatus.CORRECTED, WasteCategory.ANORGANIK));

        ScanItem item = new ScanItem(1, "Botol", WasteCategory.ANORGANIK, null, 0.9, null, FeedbackStatus.NONE, null);
        assertThrows(ValidationException.class, () -> item.correct(null));
        assertThrows(ValidationException.class, () -> item.correct(WasteCategory.ANORGANIK));
    }

    @Test
    void scanAggregateAndHelpers() {
        ScanItem high = new ScanItem(1, "Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.90, null, FeedbackStatus.NONE, null);
        ScanItem low = new ScanItem(2, "Kertas", WasteCategory.ANORGANIK, WasteSubCategory.KERTAS, 0.50, null, FeedbackStatus.NONE, null);

        Scan classified = new Scan(10, 5, "scans/x.jpg", ScanSource.AI_VISION, ScanStatus.CLASSIFIED, "catatan", List.of(high, low), NOW);
        assertEquals(10, classified.getId());
        assertEquals(5, classified.getUserId());
        assertEquals("scans/x.jpg", classified.getImagePath());
        assertEquals(ScanSource.AI_VISION, classified.getSource());
        assertEquals(ScanStatus.CLASSIFIED, classified.getStatus());
        assertEquals("catatan", classified.getNote());
        assertEquals(2, classified.getItems().size());
        assertEquals(NOW, classified.getCreatedAt());
        assertEquals(WasteCategory.ANORGANIK, classified.primaryCategory().orElseThrow());
        assertEquals(0.90, classified.maxConfidence());
        assertEquals(0.50, classified.minConfidence());
        assertTrue(classified.needsReview());

        Scan clean = new Scan(11, 5, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null, List.of(high), NOW);
        assertFalse(clean.needsReview());

        ScanItem corrected = new ScanItem(3, "Sachet", WasteCategory.ANORGANIK, null, 0.85, null, FeedbackStatus.CORRECTED, WasteCategory.RESIDU);
        Scan correctedScan = new Scan(12, 5, null, ScanSource.AI_TEXT, ScanStatus.CLASSIFIED, null, List.of(corrected), NOW);
        assertTrue(correctedScan.needsReview());

        Scan notWaste = new Scan(13, 5, null, ScanSource.AI_VISION, ScanStatus.NOT_WASTE, null, List.of(), NOW);
        assertTrue(notWaste.primaryCategory().isEmpty());
        assertEquals(0.0, notWaste.maxConfidence());
        assertEquals(0.0, notWaste.minConfidence());
        assertFalse(notWaste.needsReview());
    }

    @Test
    void scanValidatesInvariants() {
        ScanItem item = new ScanItem(1, "Botol", WasteCategory.ANORGANIK, null, 0.9, null, FeedbackStatus.NONE, null);
        List<ScanItem> sixItems = List.of(item, item, item, item, item, item);

        assertThrows(ValidationException.class, () -> new Scan(1, 0, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null, List.of(item), NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, null, ScanStatus.CLASSIFIED, null, List.of(item), NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, ScanSource.MANUAL, null, null, List.of(item), NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, "n".repeat(201), List.of(item), NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null, null, NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null, List.of(), NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null, sixItems, NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, ScanSource.AI_VISION, ScanStatus.NOT_WASTE, null, List.of(item), NOW));
        assertThrows(ValidationException.class, () -> new Scan(1, 1, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null, List.of(item), null));
    }
}
