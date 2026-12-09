package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SortOptionTest {

    @Test
    void sortsScansByAllOptions() {
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 1, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 2, 10, 0);
        LocalDateTime t3 = LocalDateTime.of(2026, 12, 3, 10, 0);

        Scan organikLow = new Scan(1, 1, null, ScanSource.AI_VISION, ScanStatus.CLASSIFIED, null,
                List.of(new ScanItem(1, "Daun", WasteCategory.ORGANIK, null, 0.50, null, FeedbackStatus.NONE, null)), t1);
        Scan b3High = new Scan(2, 1, null, ScanSource.AI_VISION, ScanStatus.CLASSIFIED, null,
                List.of(new ScanItem(2, "Baterai", WasteCategory.B3, null, 0.95, null, FeedbackStatus.NONE, null)), t2);
        Scan emptyScan = new Scan(3, 1, null, ScanSource.AI_VISION, ScanStatus.NOT_WASTE, null, List.of(), t3);

        for (SortOption option : SortOption.values()) {
            assertFalse(option.getLabel().isBlank());
        }

        List<Scan> newest = List.of(organikLow, b3High, emptyScan).stream().sorted(SortOption.NEWEST.getComparator()).toList();
        assertEquals(List.of(3, 2, 1), newest.stream().map(Scan::getId).toList());

        List<Scan> oldest = List.of(emptyScan, b3High, organikLow).stream().sorted(SortOption.OLDEST.getComparator()).toList();
        assertEquals(List.of(1, 2, 3), oldest.stream().map(Scan::getId).toList());

        List<Scan> byCat = List.of(emptyScan, b3High, organikLow).stream().sorted(SortOption.CATEGORY.getComparator()).toList();
        assertEquals(List.of(1, 2, 3), byCat.stream().map(Scan::getId).toList());

        List<Scan> confAsc = List.of(b3High, organikLow, emptyScan).stream().sorted(SortOption.CONFIDENCE_ASC.getComparator()).toList();
        assertEquals(List.of(3, 1, 2), confAsc.stream().map(Scan::getId).toList());

        List<Scan> confDesc = List.of(organikLow, emptyScan, b3High).stream().sorted(SortOption.CONFIDENCE_DESC.getComparator()).toList();
        assertEquals(List.of(2, 1, 3), confDesc.stream().map(Scan::getId).toList());
    }
}
