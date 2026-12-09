package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.FeedbackRecord;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IScanRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class ScanRepository extends InMemoryRepository<Scan, Integer> implements IScanRepository {

    private final AtomicInteger scanSeq = new AtomicInteger(1);
    private final AtomicInteger itemSeq = new AtomicInteger(1);

    public ScanRepository() {
        super(Scan::getId);
    }

    @Override
    public Scan saveNew(ScanDraft draft) {
        List<ScanItem> items = new ArrayList<>();
        for (ScanDraft.DraftItem item : draft.items()) {
            items.add(new ScanItem(
                    itemSeq.getAndIncrement(),
                    item.label(),
                    item.category(),
                    item.subCategory(),
                    item.confidence(),
                    item.reason(),
                    FeedbackStatus.NONE,
                    null
            ));
        }
        Scan scan = new Scan(
                scanSeq.getAndIncrement(),
                draft.userId(),
                draft.imagePath(),
                draft.source(),
                draft.status(),
                draft.note(),
                items,
                draft.createdAt()
        );
        storage.add(scan);
        return scan;
    }

    @Override
    public List<Scan> findByUserId(int userId) {
        return storage.stream()
                .filter(scan -> scan.getUserId() == userId)
                .toList();
    }

    @Override
    public int countAiScansSince(int userId, LocalDateTime since) {
        return (int) storage.stream()
                .filter(scan -> scan.getUserId() == userId
                        && scan.getSource().isAi()
                        && !scan.getCreatedAt().isBefore(since))
                .count();
    }

    @Override
    public void updateItemFeedback(int scanId, int itemId, FeedbackStatus feedback, WasteCategory correctedCategory) {
        Scan scan = findById(scanId).orElseThrow(() -> new IllegalStateException("Scan tidak ditemukan"));
        for (ScanItem item : scan.getItems()) {
            if (item.getId() == itemId) {
                if (feedback == FeedbackStatus.CONFIRMED) {
                    item.confirm();
                } else {
                    item.correct(correctedCategory);
                }
                return;
            }
        }
        throw new IllegalStateException("Item pindai tidak ditemukan");
    }

    @Override
    public Map<Integer, Integer> countByUserId() {
        Map<Integer, Integer> counts = new HashMap<>();
        for (Scan scan : storage) {
            counts.merge(scan.getUserId(), 1, Integer::sum);
        }
        return counts;
    }

    @Override
    public List<FeedbackRecord> findRecentCorrections(int limit) {
        List<FeedbackRecord> result = new ArrayList<>();
        List<Scan> sorted = storage.stream()
                .filter(scan -> scan.getSource().isAi())
                .sorted(Comparator.comparing(Scan::getCreatedAt).reversed()
                        .thenComparing(Comparator.comparingInt(Scan::getId).reversed()))
                .toList();
        for (Scan scan : sorted) {
            for (ScanItem item : scan.getItems()) {
                if (item.getFeedback() == FeedbackStatus.CORRECTED) {
                    result.add(new FeedbackRecord(
                            item.getLabel(),
                            item.getCategory(),
                            item.getCorrectedCategory(),
                            item.getConfidence(),
                            scan.getCreatedAt()
                    ));
                    if (result.size() >= limit) {
                        return result;
                    }
                }
            }
        }
        return result;
    }
}
