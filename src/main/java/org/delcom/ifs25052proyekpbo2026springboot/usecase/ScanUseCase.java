package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ConfidenceBand;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.SortOption;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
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
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IScanRepository;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Use case inti pemindaian sampah, normalisasi keluaran AI, kuota harian, riwayat,
 * umpan balik pengguna, dan statistik pribadi.
 */
public class ScanUseCase {

    static final int MAX_IMAGE_BYTES = 8 * 1024 * 1024;
    private static final int THUMBNAIL_MAX_SIDE = 360;

    private final IScanRepository scanRepository;
    private final DictionaryUseCase dictionaryUseCase;
    private final IWasteClassifier wasteClassifier;
    private final IImageProcessor imageProcessor;
    private final IImageStore imageStore;
    private final Clock clock;
    private final int dailyLimit;

    public ScanUseCase(
            IScanRepository scanRepository,
            DictionaryUseCase dictionaryUseCase,
            IWasteClassifier wasteClassifier,
            IImageProcessor imageProcessor,
            IImageStore imageStore,
            Clock clock,
            int dailyLimit
    ) {
        this.scanRepository = scanRepository;
        this.dictionaryUseCase = dictionaryUseCase;
        this.wasteClassifier = wasteClassifier;
        this.imageProcessor = imageProcessor;
        this.imageStore = imageStore;
        this.clock = clock;
        this.dailyLimit = dailyLimit;
    }

    public ScanOutcome scanImage(int userId, byte[] rawBytes, boolean savePhoto) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new ValidationException("Pilih atau ambil foto terlebih dahulu.");
        }
        if (rawBytes.length > MAX_IMAGE_BYTES) {
            throw new ValidationException("Ukuran foto terlalu besar (maksimal 8 MB).");
        }
        ProcessedImage processed = imageProcessor.process(rawBytes);
        ensureQuotaAvailable(userId);

        ClassificationResult rawResult = wasteClassifier.classify(new ClassificationRequest(processed, null, "id"));
        List<ScanDraft.DraftItem> normalized = normalizeItems(rawResult);
        ScanStatus status = (!rawResult.isWaste() || normalized.isEmpty()) ? ScanStatus.NOT_WASTE : ScanStatus.CLASSIFIED;

        String imagePath = null;
        if (savePhoto) {
            ProcessedImage thumb = imageProcessor.thumbnail(processed, THUMBNAIL_MAX_SIDE);
            imagePath = imageStore.store("scans", processed.bytes(), thumb.bytes());
        }

        Scan saved = scanRepository.saveNew(new ScanDraft(
                userId,
                imagePath,
                ScanSource.AI_VISION,
                status,
                null,
                status == ScanStatus.NOT_WASTE ? List.of() : normalized,
                LocalDateTime.now(clock)
        ));
        return new ScanOutcome(saved, remainingQuota(userId), rawResult.imageQuality());
    }

    public ScanOutcome scanText(int userId, String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.length() < 2) {
            throw new ValidationException("Ketik minimal 2 huruf.");
        }
        if (trimmed.length() > 80) {
            throw new ValidationException("Teks pencarian maksimal 80 karakter.");
        }

        Optional<DictionaryEntry> dictHit = dictionaryUseCase.lookup(trimmed);
        if (dictHit.isPresent()) {
            DictionaryEntry entry = dictHit.get();
            Scan saved = scanRepository.saveNew(new ScanDraft(
                    userId,
                    null,
                    ScanSource.DICTIONARY,
                    ScanStatus.CLASSIFIED,
                    trimmed,
                    List.of(new ScanDraft.DraftItem(entry.getName(), entry.getCategory(), entry.getSubCategory(), 1.0, entry.getTip())),
                    LocalDateTime.now(clock)
            ));
            return new ScanOutcome(saved, remainingQuota(userId), ImageQuality.OK);
        }

        ensureQuotaAvailable(userId);
        ClassificationResult rawResult = wasteClassifier.classify(new ClassificationRequest(null, trimmed, "id"));
        List<ScanDraft.DraftItem> normalized = normalizeItems(rawResult);
        ScanStatus status = (!rawResult.isWaste() || normalized.isEmpty()) ? ScanStatus.NOT_WASTE : ScanStatus.CLASSIFIED;

        Scan saved = scanRepository.saveNew(new ScanDraft(
                userId,
                null,
                ScanSource.AI_TEXT,
                status,
                trimmed,
                status == ScanStatus.NOT_WASTE ? List.of() : normalized,
                LocalDateTime.now(clock)
        ));
        return new ScanOutcome(saved, remainingQuota(userId), rawResult.imageQuality());
    }

    public Scan saveManual(int userId, String label, WasteCategory category, WasteSubCategory subCategory) {
        String sanitizedLabel = sanitizeText(label, 60);
        if (sanitizedLabel.isEmpty()) {
            throw new ValidationException("Nama benda harus 1 sampai 60 karakter.");
        }
        if (category == null) {
            throw new ValidationException("Kategori sampah wajib diisi.");
        }
        if (subCategory != null && subCategory.parent() != category) {
            throw new ValidationException("Sub-kategori tidak sesuai dengan kategori utama.");
        }
        return scanRepository.saveNew(new ScanDraft(
                userId,
                null,
                ScanSource.MANUAL,
                ScanStatus.CLASSIFIED,
                null,
                List.of(new ScanDraft.DraftItem(sanitizedLabel, category, subCategory, 1.0, null)),
                LocalDateTime.now(clock)
        ));
    }

    public Scan getScan(int userId, int scanId) {
        return scanRepository.findById(scanId)
                .filter(scan -> scan.getUserId() == userId)
                .orElseThrow(() -> new EntityNotFoundException("Data pindai tidak ditemukan."));
    }

    public List<Scan> history(int userId, ScanFilter filter, SortOption sortOption) {
        SortOption effectiveSort = sortOption == null ? SortOption.NEWEST : sortOption;
        return scanRepository.findByUserId(userId).stream()
                .filter(scan -> matchesFilter(scan, filter))
                .sorted(effectiveSort.getComparator())
                .toList();
    }

    public void deleteScan(int userId, int scanId) {
        Scan scan = getScan(userId, scanId);
        if (scan.getImagePath() != null) {
            imageStore.delete(scan.getImagePath());
        }
        scanRepository.deleteById(scanId);
    }

    public void giveFeedback(int userId, int scanId, int itemId, boolean correct, WasteCategory correctedCategory) {
        Scan scan = getScan(userId, scanId);
        ScanItem item = scan.getItems().stream()
                .filter(candidate -> candidate.getId() == itemId)
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Data pindai tidak ditemukan."));

        if (correct) {
            item.confirm();
            scanRepository.updateItemFeedback(scanId, itemId, FeedbackStatus.CONFIRMED, null);
        } else {
            item.correct(correctedCategory);
            scanRepository.updateItemFeedback(scanId, itemId, FeedbackStatus.CORRECTED, correctedCategory);
        }
    }

    public WasteStats stats(int userId) {
        List<Scan> scans = scanRepository.findByUserId(userId);
        Map<WasteCategory, Integer> byCategory = new EnumMap<>(WasteCategory.class);
        for (WasteCategory category : WasteCategory.values()) {
            byCategory.put(category, 0);
        }

        LocalDateTime weekStart = LocalDate.now(clock).minusDays(6).atStartOfDay();
        int scansThisWeek = 0;
        int totalItems = 0;
        int correctedCount = 0;
        double confidenceSum = 0.0;
        Map<String, Integer> labelCounts = new HashMap<>();

        for (Scan scan : scans) {
            if (!scan.getCreatedAt().isBefore(weekStart)) {
                scansThisWeek++;
            }
            for (ScanItem item : scan.getItems()) {
                totalItems++;
                byCategory.merge(item.effectiveCategory(), 1, Integer::sum);
                if (item.getFeedback() == FeedbackStatus.CORRECTED) {
                    correctedCount++;
                }
                confidenceSum += item.getConfidence();
                labelCounts.merge(item.getLabel(), 1, Integer::sum);
            }
        }

        double avgConfidence = totalItems == 0 ? 0.0 : confidenceSum / totalItems;
        List<String> topLabels = labelCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(5)
                .map(Map.Entry::getKey)
                .toList();

        return new WasteStats(scans.size(), totalItems, Map.copyOf(byCategory),
                scansThisWeek, correctedCount, avgConfidence, topLabels);
    }

    public int remainingQuota(int userId) {
        LocalDateTime startOfDay = LocalDate.now(clock).atStartOfDay();
        int used = scanRepository.countAiScansSince(userId, startOfDay);
        return Math.max(0, dailyLimit - used);
    }

    private void ensureQuotaAvailable(int userId) {
        if (remainingQuota(userId) <= 0) {
            throw new QuotaExceededException(
                    "Batas pindai AI hari ini sudah tercapai (" + dailyLimit + "x). Kamu masih bisa memakai Kamus atau memilih manual.");
        }
    }

    private static boolean matchesFilter(Scan scan, ScanFilter filter) {
        if (filter == null) {
            return true;
        }
        if (filter.category() != null) {
            boolean hasCategory = scan.getItems().stream()
                    .anyMatch(item -> item.effectiveCategory() == filter.category());
            if (!hasCategory) {
                return false;
            }
        }
        LocalDate scanDate = scan.getCreatedAt().toLocalDate();
        if (filter.from() != null && scanDate.isBefore(filter.from())) {
            return false;
        }
        if (filter.to() != null && scanDate.isAfter(filter.to())) {
            return false;
        }
        if (filter.onlyUnsure()) {
            return scan.getItems().stream().anyMatch(item ->
                    ConfidenceBand.of(item.getConfidence()) == ConfidenceBand.LOW
                            || item.getFeedback() == FeedbackStatus.CORRECTED);
        }
        return true;
    }

    static List<ScanDraft.DraftItem> normalizeItems(ClassificationResult result) {
        if (result == null || !result.isWaste() || result.items() == null) {
            return List.of();
        }
        List<ScanDraft.DraftItem> valid = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<ClassifiedItem> sorted = result.items().stream()
                .filter(item -> item != null && item.category() != null)
                .sorted(Comparator.comparingDouble((ClassifiedItem c) -> clampConfidence(c.confidence())).reversed())
                .toList();

        for (ClassifiedItem raw : sorted) {
            String cleanLabel = sanitizeText(raw.label(), 60);
            if (cleanLabel.isEmpty()) {
                continue;
            }
            String dedupeKey = cleanLabel.toLowerCase(Locale.ROOT) + "|" + raw.category().name();
            if (!seen.add(dedupeKey)) {
                continue;
            }
            WasteSubCategory sub = raw.subCategory();
            if (sub != null && sub.parent() != raw.category()) {
                sub = null;
            }
            double conf = clampConfidence(raw.confidence());
            String cleanReason = sanitizeReason(raw.reason());
            valid.add(new ScanDraft.DraftItem(cleanLabel, raw.category(), sub, conf, cleanReason));
            if (valid.size() == 5) {
                break;
            }
        }
        return valid;
    }

    private static double clampConfidence(double confidence) {
        if (Double.isNaN(confidence)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, confidence));
    }

    private static String sanitizeText(String raw, int maxLen) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.replaceAll("\\p{Cntrl}", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned.length() > maxLen ? cleaned.substring(0, maxLen).trim() : cleaned;
    }

    private static String sanitizeReason(String raw) {
        if (raw == null) {
            return null;
        }
        String withoutUrls = raw.replaceAll("(?i)(https?://\\S+|www\\.\\S+)", "");
        String cleaned = sanitizeText(withoutUrls, 200);
        return cleaned.isEmpty() ? null : cleaned;
    }
}
