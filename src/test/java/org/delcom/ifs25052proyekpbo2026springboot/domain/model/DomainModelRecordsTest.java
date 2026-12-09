package org.delcom.ifs25052proyekpbo2026springboot.domain.model;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainModelRecordsTest {

    @Test
    void constructsAllDomainRecords() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 9, 10, 0);
        ProcessedImage image = new ProcessedImage(new byte[]{1, 2}, "image/jpeg", 640, 480);
        ClassificationRequest req = new ClassificationRequest(image, "botol", "id");
        ClassifiedItem classifiedItem = new ClassifiedItem("Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.9, "PET");
        ClassificationResult res = new ClassificationResult(true, ImageQuality.OK, List.of(classifiedItem), ScanSource.AI_VISION);
        ScanDraft.DraftItem draftItem = new ScanDraft.DraftItem("Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.9, "PET");
        ScanDraft draft = new ScanDraft(1, "scans/a.jpg", ScanSource.AI_VISION, ScanStatus.CLASSIFIED, "note", List.of(draftItem), now);
        Scan scan = new Scan(1, 1, "scans/a.jpg", ScanSource.AI_VISION, ScanStatus.CLASSIFIED, "note",
                List.of(new ScanItem(1, "Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.9, "PET", FeedbackStatus.NONE, null)), now);
        ScanOutcome outcome = new ScanOutcome(scan, 19, ImageQuality.OK);
        ScanFilter filter = new ScanFilter(WasteCategory.ANORGANIK, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 9), true);
        WasteStats stats = new WasteStats(1, 1, Map.of(WasteCategory.ANORGANIK, 1), 1, 0, 0.9, List.of("Botol"));
        GlobalStats global = new GlobalStats(1, 1, 1, Map.of(WasteCategory.ANORGANIK, 1), 1, 0, 1.0);
        FeedbackRecord fb = new FeedbackRecord("Botol", WasteCategory.ANORGANIK, WasteCategory.RESIDU, 0.7, now);
        UserSummary summary = new UserSummary(new User(1, "u", "h", "U", Role.USER, null), 1);

        assertEquals(640, req.image().width());
        assertTrue(res.isWaste());
        assertEquals("Botol", draft.items().get(0).label());
        assertEquals(19, outcome.remainingQuota());
        assertTrue(filter.onlyUnsure());
        assertEquals(1, stats.totalScans());
        assertEquals(1.0, global.accuracy());
        assertEquals(WasteCategory.RESIDU, fb.correctedCategory());
        assertEquals(1, summary.scanCount());
    }
}
