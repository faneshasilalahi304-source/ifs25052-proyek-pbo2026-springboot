package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.FeedbackRecord;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.GlobalStats;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Use case statistik global dan antrean koreksi anonim khusus ADMIN.
 */
public class AdminStatsUseCase {

    private final IUserRepository userRepository;
    private final IScanRepository scanRepository;

    public AdminStatsUseCase(IUserRepository userRepository, IScanRepository scanRepository) {
        this.userRepository = userRepository;
        this.scanRepository = scanRepository;
    }

    public GlobalStats globalStats(User actor) {
        requireAdmin(actor);
        int userCount = userRepository.findAll().size();
        List<Scan> scans = scanRepository.findAll();

        Map<WasteCategory, Integer> byCategory = new EnumMap<>(WasteCategory.class);
        for (WasteCategory category : WasteCategory.values()) {
            byCategory.put(category, 0);
        }

        int totalItems = 0;
        int confirmed = 0;
        int corrected = 0;

        for (Scan scan : scans) {
            for (ScanItem item : scan.getItems()) {
                totalItems++;
                byCategory.merge(item.effectiveCategory(), 1, Integer::sum);
                if (scan.getSource().isAi()) {
                    if (item.getFeedback() == FeedbackStatus.CONFIRMED) {
                        confirmed++;
                    } else if (item.getFeedback() == FeedbackStatus.CORRECTED) {
                        corrected++;
                    }
                }
            }
        }

        int totalFeedback = confirmed + corrected;
        Double accuracy = totalFeedback == 0 ? null : (double) confirmed / totalFeedback;
        return new GlobalStats(userCount, scans.size(), totalItems, Map.copyOf(byCategory), confirmed, corrected, accuracy);
    }

    public List<FeedbackRecord> recentCorrections(User actor, int limit) {
        requireAdmin(actor);
        return scanRepository.findRecentCorrections(limit);
    }

    private static void requireAdmin(User actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new ForbiddenException("Anda tidak memiliki akses ke fitur ini.");
        }
    }
}
