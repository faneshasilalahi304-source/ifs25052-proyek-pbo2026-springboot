package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.FeedbackRecord;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepositoriesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
    private static final LocalDateTime NOW = LocalDateTime.now(CLOCK);

    @Test
    void userRepositoryCrudAndUsernameLookup() {
        UserRepository repo = new UserRepository();
        User u = repo.saveNew("Sari", "hash", "Sari Dewi", Role.USER);
        User u2 = new User(99, "dimas", "hash", "Dimas", Role.USER, null);
        repo.save(u2);
        assertEquals(1, u.getId());
        assertTrue(repo.findByUsername("sari").isPresent());
        assertTrue(repo.findByUsername(null).isEmpty());
        assertTrue(repo.findByUsername("lain").isEmpty());

        u2.updateFullName("Dimas Baru");
        repo.save(u2);
        assertEquals("Dimas Baru", repo.findById(99).orElseThrow().getFullName());
        assertEquals(2, repo.findAll().size());

        repo.deleteById(1);
        assertTrue(repo.findById(1).isEmpty());
    }

    @Test
    void scanRepositoryCrudQuotaFeedbackAndCorrections() {
        ScanRepository repo = new ScanRepository();
        Scan s1 = repo.saveNew(new ScanDraft(1, "scans/1.jpg", ScanSource.AI_VISION, ScanStatus.CLASSIFIED, "n",
                List.of(
                        new ScanDraft.DraftItem("Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.9, "PET"),
                        new ScanDraft.DraftItem("Baterai", WasteCategory.ANORGANIK, null, 0.5, "Silinder")
                ), NOW.minusHours(2)));
        Scan s2 = repo.saveNew(new ScanDraft(1, null, ScanSource.DICTIONARY, ScanStatus.CLASSIFIED, "sachet",
                List.of(new ScanDraft.DraftItem("Sachet", WasteCategory.ANORGANIK, null, 1.0, null)), NOW.minusHours(1)));
        Scan s3 = repo.saveNew(new ScanDraft(2, null, ScanSource.AI_TEXT, ScanStatus.CLASSIFIED, "lampu",
                List.of(new ScanDraft.DraftItem("Lampu", WasteCategory.RESIDU, null, 0.6, null)), NOW));

        assertEquals(2, repo.findByUserId(1).size());
        assertEquals(1, repo.countAiScansSince(1, NOW.minusHours(3)));
        assertEquals(0, repo.countAiScansSince(1, NOW));
        assertEquals(Map.of(1, 2, 2, 1), repo.countByUserId());

        repo.updateItemFeedback(s1.getId(), s1.getItems().get(0).getId(), FeedbackStatus.CONFIRMED, null);
        repo.updateItemFeedback(s1.getId(), s1.getItems().get(1).getId(), FeedbackStatus.CORRECTED, WasteCategory.B3);
        repo.updateItemFeedback(s2.getId(), s2.getItems().get(0).getId(), FeedbackStatus.CORRECTED, WasteCategory.RESIDU);
        repo.updateItemFeedback(s3.getId(), s3.getItems().get(0).getId(), FeedbackStatus.CORRECTED, WasteCategory.B3);

        List<FeedbackRecord> corrections = repo.findRecentCorrections(1);
        assertEquals(1, corrections.size());
        assertEquals("Lampu", corrections.get(0).label());
        assertEquals(2, repo.findRecentCorrections(10).size());

        assertThrows(IllegalStateException.class,
                () -> repo.updateItemFeedback(999, 1, FeedbackStatus.CONFIRMED, null));
        assertThrows(IllegalStateException.class,
                () -> repo.updateItemFeedback(s1.getId(), 999, FeedbackStatus.CONFIRMED, null));

        repo.deleteById(s1.getId());
        assertTrue(repo.findById(s1.getId()).isEmpty());
    }

    @Test
    void dictionaryRepositoryAndSeedCoversAllSubCategories() {
        DictionaryRepository repo = new DictionaryRepository();
        DictionarySeed.seedIfEmpty(repo, CLOCK);
        long firstCount = repo.count();
        assertTrue(firstCount >= 60);

        // Idempoten saat dipanggil lagi
        DictionarySeed.seedIfEmpty(repo, CLOCK);
        assertEquals(firstCount, repo.count());

        Set<WasteSubCategory> covered = EnumSet.noneOf(WasteSubCategory.class);
        for (DictionaryEntry entry : repo.findAll()) {
            if (entry.getSubCategory() != null) {
                covered.add(entry.getSubCategory());
            }
        }
        assertEquals(EnumSet.allOf(WasteSubCategory.class), covered);
        assertTrue(repo.findByNameKey("botol plastik bening").isPresent());
        assertTrue(repo.findByNameKey("tidak-ada").isEmpty());
    }
}
