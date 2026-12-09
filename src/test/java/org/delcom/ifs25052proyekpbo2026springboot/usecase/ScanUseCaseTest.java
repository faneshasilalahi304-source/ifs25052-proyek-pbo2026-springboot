package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.ScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.QuotaExceededException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationRequest;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassificationResult;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ClassifiedItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanFilter;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanOutcome;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.WasteStats;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageStore;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IWasteClassifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
    private static final User ADMIN = new User(1, "admin", "h", "Admin", Role.ADMIN, null);

    private ScanRepository scanRepository;
    private DictionaryUseCase dictionaryUseCase;
    private AtomicReference<ClassificationResult> scriptedResult;
    private AtomicReference<RuntimeException> scriptedError;
    private List<String> deletedPaths;
    private ScanUseCase scanUseCase;

    @BeforeEach
    void setUp() {
        scanRepository = new ScanRepository();
        dictionaryUseCase = new DictionaryUseCase(new DictionaryRepository(), CLOCK);
        scriptedResult = new AtomicReference<>();
        scriptedError = new AtomicReference<>();
        deletedPaths = new ArrayList<>();

        IWasteClassifier fakeClassifier = req -> {
            if (scriptedError.get() != null) {
                throw scriptedError.get();
            }
            return scriptedResult.get();
        };
        IImageProcessor fakeProcessor = new IImageProcessor() {
            @Override
            public ProcessedImage process(byte[] raw) {
                return new ProcessedImage(new byte[]{1, 2, 3}, "image/jpeg", 800, 600);
            }

            @Override
            public ProcessedImage processProfile(byte[] raw) {
                return new ProcessedImage(new byte[]{4, 5}, "image/jpeg", 256, 256);
            }

            @Override
            public ProcessedImage thumbnail(ProcessedImage image, int maxSide) {
                return new ProcessedImage(new byte[]{6, 7}, "image/jpeg", 360, 270);
            }
        };
        IImageStore fakeStore = new IImageStore() {
            @Override
            public String store(String subDir, byte[] jpegBytes, byte[] thumbnailBytes) {
                return subDir + "/sample.jpg";
            }

            @Override
            public String storeSingle(String subDir, byte[] jpegBytes) {
                return subDir + "/profile.jpg";
            }

            @Override
            public void delete(String relativePath) {
                deletedPaths.add(relativePath);
            }
        };

        scanUseCase = new ScanUseCase(scanRepository, dictionaryUseCase, fakeClassifier, fakeProcessor, fakeStore, CLOCK, 2);
    }

    @Test
    void validatesImageAndPreservesQuotaOnAiFailure() {
        assertThrows(ValidationException.class, () -> scanUseCase.scanImage(10, null, true));
        assertThrows(ValidationException.class, () -> scanUseCase.scanImage(10, new byte[0], true));
        assertThrows(ValidationException.class, () -> scanUseCase.scanImage(10, new byte[ScanUseCase.MAX_IMAGE_BYTES + 1], true));

        scriptedError.set(new AiUnavailableException("down"));
        assertThrows(AiUnavailableException.class, () -> scanUseCase.scanImage(10, new byte[]{1}, true));
        assertEquals(2, scanUseCase.remainingQuota(10));
        assertTrue(scanRepository.findByUserId(10).isEmpty());
    }

    @Test
    void normalizesHostileAiOutputAndEnforcesSafetyAndQuota() {
        List<ClassifiedItem> hostileItems = new ArrayList<>();
        hostileItems.add(null);
        hostileItems.add(new ClassifiedItem("Tanpa Kategori", null, null, 0.9, null));
        hostileItems.add(new ClassifiedItem("  \n\t ", WasteCategory.ORGANIK, null, 0.9, null));
        hostileItems.add(new ClassifiedItem("Baterai\tKecil", WasteCategory.B3, WasteSubCategory.PLASTIK, 0.45, "Lihat https://evil.test dan www.spam.id"));
        hostileItems.add(new ClassifiedItem("Baterai Kecil", WasteCategory.B3, WasteSubCategory.BATERAI, 0.30, "duplikat"));
        hostileItems.add(new ClassifiedItem("A".repeat(75), WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 1.5, "https://onlyurl.test"));
        hostileItems.add(new ClassifiedItem("NaN Item", WasteCategory.RESIDU, WasteSubCategory.RESIDU_LAIN, Double.NaN, "r".repeat(220)));
        hostileItems.add(new ClassifiedItem("Item 4", WasteCategory.ORGANIK, WasteSubCategory.SISA_MAKANAN, -0.4, null));
        hostileItems.add(new ClassifiedItem("Item 5", WasteCategory.ANORGANIK, null, 0.7, "Kertas bersih"));
        hostileItems.add(new ClassifiedItem("Item 6 Terbuang", WasteCategory.ANORGANIK, WasteSubCategory.LOGAM, 0.1, null));

        scriptedResult.set(new ClassificationResult(true, ImageQuality.OK, hostileItems, ScanSource.AI_VISION));
        ScanOutcome first = scanUseCase.scanImage(10, new byte[]{1, 2}, true);
        assertEquals("scans/sample.jpg", first.scan().getImagePath());
        assertEquals(ScanStatus.CLASSIFIED, first.scan().getStatus());
        assertEquals(5, first.scan().getItems().size());
        assertEquals(1, first.remainingQuota());

        // B3 low-confidence stays B3 with caution, mismatched subCategory becomes null, URL removed
        ScanItem b3Item = first.scan().getItems().stream()
                .filter(i -> i.getLabel().equals("Baterai Kecil"))
                .findFirst().orElseThrow();
        assertEquals(WasteCategory.B3, b3Item.getCategory());
        assertNull(b3Item.getSubCategory());
        assertTrue(b3Item.needsCaution());
        assertEquals("Lihat dan", b3Item.getReason());

        ScanItem longLabelItem = first.scan().getItems().get(0);
        assertEquals(60, longLabelItem.getLabel().length());
        assertEquals(1.0, longLabelItem.getConfidence());
        assertNull(longLabelItem.getReason());

        // Second scan with savePhoto=false and isWaste=false -> NOT_WASTE, quota becomes 0
        scriptedResult.set(new ClassificationResult(false, ImageQuality.BLUR, List.of(), ScanSource.AI_VISION));
        ScanOutcome notWaste = scanUseCase.scanImage(10, new byte[]{1, 2}, false);
        assertNull(notWaste.scan().getImagePath());
        assertEquals(ScanStatus.NOT_WASTE, notWaste.scan().getStatus());
        assertEquals(ImageQuality.BLUR, notWaste.imageQuality());
        assertEquals(0, notWaste.remainingQuota());

        // Third scan hits quota
        assertThrows(QuotaExceededException.class, () -> scanUseCase.scanImage(10, new byte[]{1}, false));

        // Direct normalizeItems edge cases
        assertTrue(ScanUseCase.normalizeItems(null).isEmpty());
        assertTrue(ScanUseCase.normalizeItems(new ClassificationResult(true, ImageQuality.OK, null, ScanSource.AI_VISION)).isEmpty());
        assertTrue(ScanUseCase.normalizeItems(new ClassificationResult(true, ImageQuality.OK, List.of(new ClassifiedItem("   ", WasteCategory.RESIDU, null, 0.5, null)), ScanSource.AI_VISION)).isEmpty());

        // Also test scanImage when isWaste=true but empty items -> NOT_WASTE, and scanText when isWaste=false -> NOT_WASTE
        ScanUseCase limitless = new ScanUseCase(scanRepository, dictionaryUseCase,
                req -> req.image() != null
                        ? new ClassificationResult(true, ImageQuality.NO_OBJECT, List.of(), ScanSource.AI_VISION)
                        : new ClassificationResult(false, ImageQuality.OK, List.of(), ScanSource.AI_TEXT),
                new IImageProcessor() {
                    @Override public ProcessedImage process(byte[] raw) { return new ProcessedImage(raw, "image/jpeg", 10, 10); }
                    @Override public ProcessedImage processProfile(byte[] raw) { return null; }
                    @Override public ProcessedImage thumbnail(ProcessedImage image, int maxSide) { return null; }
                }, null, CLOCK, 10);
        assertEquals(ScanStatus.NOT_WASTE, limitless.scanImage(11, new byte[]{1}, false).scan().getStatus());
        assertEquals(ScanStatus.NOT_WASTE, limitless.scanText(11, "bukan sampah").scan().getStatus());
        ScanUseCase textEmptyItems = new ScanUseCase(scanRepository, dictionaryUseCase,
                req -> new ClassificationResult(true, ImageQuality.OK, List.of(), ScanSource.AI_TEXT),
                null, null, CLOCK, 10);
        assertEquals(ScanStatus.NOT_WASTE, textEmptyItems.scanText(11, "kosong item").scan().getStatus());
    }

    @Test
    void scanTextUsesDictionaryFirstThenAiFallbackAndManualWorks() {
        dictionaryUseCase.add(ADMIN, "Kardus Bekas", List.of("karton"), WasteCategory.ANORGANIK, WasteSubCategory.KERTAS, "Lipat rata");

        assertThrows(ValidationException.class, () -> scanUseCase.scanText(10, null));
        assertThrows(ValidationException.class, () -> scanUseCase.scanText(10, "a"));
        assertThrows(ValidationException.class, () -> scanUseCase.scanText(10, "a".repeat(81)));

        // Dictionary hit does NOT consume AI quota
        ScanOutcome dictOutcome = scanUseCase.scanText(10, "karton");
        assertEquals(ScanSource.DICTIONARY, dictOutcome.scan().getSource());
        assertEquals(2, dictOutcome.remainingQuota());
        assertEquals(1.0, dictOutcome.scan().getItems().get(0).getConfidence());

        // Dictionary miss falls back to AI text
        scriptedResult.set(new ClassificationResult(true, ImageQuality.OK,
                List.of(new ClassifiedItem("Popok", WasteCategory.RESIDU, WasteSubCategory.POPOK_PEMBALUT, 0.85, "Residu higienis")),
                ScanSource.AI_TEXT));
        ScanOutcome aiText = scanUseCase.scanText(10, "popok sekali pakai");
        assertEquals(ScanSource.AI_TEXT, aiText.scan().getSource());
        assertEquals(1, aiText.remainingQuota());

        // Manual save validation & success
        assertThrows(ValidationException.class, () -> scanUseCase.saveManual(10, null, WasteCategory.ORGANIK, null));
        assertThrows(ValidationException.class, () -> scanUseCase.saveManual(10, " ", WasteCategory.ORGANIK, null));
        assertThrows(ValidationException.class, () -> scanUseCase.saveManual(10, "Daun", null, null));
        assertThrows(ValidationException.class, () -> scanUseCase.saveManual(10, "Daun", WasteCategory.ORGANIK, WasteSubCategory.PLASTIK));

        Scan manual = scanUseCase.saveManual(10, "Daun Jambu", WasteCategory.ORGANIK, null);
        assertEquals(ScanSource.MANUAL, manual.getSource());
        assertEquals(1.0, manual.getItems().get(0).getConfidence());
    }

    @Test
    void ownershipFeedbackHistoryStatsAndDeleteWork() {
        scriptedResult.set(new ClassificationResult(true, ImageQuality.OK,
                List.of(new ClassifiedItem("Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.90, null)),
                ScanSource.AI_VISION));
        ScanOutcome s1 = scanUseCase.scanImage(10, new byte[]{1}, true);

        // Older scan from 10 days ago
        Scan oldScan = scanRepository.saveNew(new ScanDraft(10, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null,
                List.of(new ScanDraft.DraftItem("Baterai", WasteCategory.RESIDU, null, 0.45, null)),
                LocalDateTime.now(CLOCK).minusDays(10)));

        // Ownership & missing ID
        assertEquals(s1.scan().getId(), scanUseCase.getScan(10, s1.scan().getId()).getId());
        assertThrows(EntityNotFoundException.class, () -> scanUseCase.getScan(99, s1.scan().getId()));
        assertThrows(EntityNotFoundException.class, () -> scanUseCase.getScan(10, 9999));

        // Feedback
        int itemId = s1.scan().getItems().get(0).getId();
        assertThrows(EntityNotFoundException.class, () -> scanUseCase.giveFeedback(10, s1.scan().getId(), 9999, true, null));
        scanUseCase.giveFeedback(10, s1.scan().getId(), itemId, true, null);
        assertEquals(FeedbackStatus.CONFIRMED, scanUseCase.getScan(10, s1.scan().getId()).getItems().get(0).getFeedback());
        scanUseCase.giveFeedback(10, s1.scan().getId(), itemId, false, WasteCategory.RESIDU);
        assertEquals(FeedbackStatus.CORRECTED, scanUseCase.getScan(10, s1.scan().getId()).getItems().get(0).getFeedback());

        // History filters & sort
        assertEquals(2, scanUseCase.history(10, null, null).size());
        assertEquals(1, scanUseCase.history(10, new ScanFilter(WasteCategory.RESIDU, LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 9), true), SortOption.OLDEST).size());
        assertEquals(0, scanUseCase.history(10, new ScanFilter(WasteCategory.B3, null, null, false), SortOption.NEWEST).size());
        assertEquals(0, scanUseCase.history(10, new ScanFilter(null, LocalDate.of(2026, 12, 10), null, false), SortOption.NEWEST).size());
        assertEquals(1, scanUseCase.history(10, new ScanFilter(null, null, LocalDate.of(2026, 12, 1), false), SortOption.NEWEST).size());
        assertEquals(0, scanUseCase.history(10, new ScanFilter(null, null, null, true), SortOption.NEWEST).stream()
                .filter(s -> s.getId() == -1).count());

        Scan highClean = scanUseCase.saveManual(10, "Kertas", WasteCategory.ANORGANIK, WasteSubCategory.KERTAS);
        List<Scan> unsure = scanUseCase.history(10, new ScanFilter(null, null, null, true), SortOption.NEWEST);
        assertFalse(unsure.stream().anyMatch(s -> s.getId() == highClean.getId()));

        // Stats
        WasteStats stats = scanUseCase.stats(10);
        assertEquals(3, stats.totalScans());
        assertEquals(3, stats.totalItems());
        assertEquals(2, stats.scansThisWeek());
        assertEquals(1, stats.correctedCount());
        assertEquals(0, scanUseCase.stats(999).totalScans());

        // Delete with image & without image
        scanUseCase.deleteScan(10, s1.scan().getId());
        assertEquals(List.of("scans/sample.jpg"), deletedPaths);
        scanUseCase.deleteScan(10, oldScan.getId());
        assertEquals(1, deletedPaths.size());
    }
}
