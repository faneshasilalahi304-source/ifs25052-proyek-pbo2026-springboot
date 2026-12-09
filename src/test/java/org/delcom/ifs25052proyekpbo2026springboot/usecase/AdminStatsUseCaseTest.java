package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.ScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.GlobalStats;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdminStatsUseCaseTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 10, 0);

    private UserRepository userRepository;
    private ScanRepository scanRepository;
    private AdminStatsUseCase adminStatsUseCase;
    private User admin;
    private User regular;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        scanRepository = new ScanRepository();
        adminStatsUseCase = new AdminStatsUseCase(userRepository, scanRepository);
        admin = userRepository.saveNew("admin", "h", "Admin", Role.ADMIN);
        regular = userRepository.saveNew("sari", "h", "Sari", Role.USER);
    }

    @Test
    void enforcesAdminAndCalculatesAccuracyFromAiScansOnly() {
        assertThrows(ForbiddenException.class, () -> adminStatsUseCase.globalStats(null));
        assertThrows(ForbiddenException.class, () -> adminStatsUseCase.globalStats(regular));
        assertThrows(ForbiddenException.class, () -> adminStatsUseCase.recentCorrections(regular, 10));

        GlobalStats empty = adminStatsUseCase.globalStats(admin);
        assertEquals(2, empty.users());
        assertEquals(0, empty.scans());
        assertNull(empty.accuracy());

        Scan aiScan = scanRepository.saveNew(new ScanDraft(regular.getId(), null, ScanSource.AI_VISION, ScanStatus.CLASSIFIED, null,
                List.of(
                        new ScanDraft.DraftItem("Botol", WasteCategory.ANORGANIK, null, 0.9, null),
                        new ScanDraft.DraftItem("Baterai", WasteCategory.RESIDU, null, 0.5, null),
                        new ScanDraft.DraftItem("Kertas", WasteCategory.ANORGANIK, null, 0.8, null)
                ), NOW));
        scanRepository.updateItemFeedback(aiScan.getId(), aiScan.getItems().get(0).getId(), FeedbackStatus.CONFIRMED, null);
        scanRepository.updateItemFeedback(aiScan.getId(), aiScan.getItems().get(1).getId(), FeedbackStatus.CORRECTED, WasteCategory.B3);

        Scan dictScan = scanRepository.saveNew(new ScanDraft(regular.getId(), null, ScanSource.DICTIONARY, ScanStatus.CLASSIFIED, null,
                List.of(new ScanDraft.DraftItem("Sachet", WasteCategory.ANORGANIK, null, 1.0, null)), NOW));
        scanRepository.updateItemFeedback(dictScan.getId(), dictScan.getItems().get(0).getId(), FeedbackStatus.CONFIRMED, null);

        GlobalStats stats = adminStatsUseCase.globalStats(admin);
        assertEquals(2, stats.scans());
        assertEquals(4, stats.items());
        assertEquals(1, stats.confirmed());
        assertEquals(1, stats.corrected());
        assertEquals(0.5, stats.accuracy());
        assertEquals(1, stats.byCategory().get(WasteCategory.B3));
        assertEquals(1, adminStatsUseCase.recentCorrections(admin, 10).size());
    }
}
