package org.delcom.ifs25052proyekpbo2026springboot.domain.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.FeedbackRecord;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface IScanRepository extends IRepository<Scan, Integer> {

    Scan saveNew(ScanDraft draft);

    List<Scan> findByUserId(int userId);

    int countAiScansSince(int userId, LocalDateTime since);

    void updateItemFeedback(int scanId, int itemId, FeedbackStatus feedback, WasteCategory correctedCategory);

    Map<Integer, Integer> countByUserId();

    List<FeedbackRecord> findRecentCorrections(int limit);
}
