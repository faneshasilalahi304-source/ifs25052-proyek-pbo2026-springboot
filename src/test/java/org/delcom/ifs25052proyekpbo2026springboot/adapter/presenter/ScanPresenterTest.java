package org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScanPresenterTest {

    private final ScanPresenter presenter = new ScanPresenter();

    @Test
    void formatsConfidenceDatesRelativeTimesAndAccessibilityText() {
        assertEquals("87%", presenter.formatConfidencePercent(0.873));
        assertEquals("Yakin", presenter.confidenceLabel(0.92));
        assertEquals("Cukup yakin", presenter.confidenceLabel(0.65));
        assertEquals("Tidak yakin", presenter.confidenceLabel(0.45));
        assertEquals("92% (Yakin)", presenter.formatConfidenceWithLabel(0.92));

        LocalDateTime time = LocalDateTime.of(2026, 12, 9, 14, 5);
        assertEquals("9 Des 2026, 14.05", presenter.formatDateTime(time));
        assertEquals("Baru saja", presenter.formatRelativeTime(time, time.plusSeconds(30)));
        assertEquals("15 menit lalu", presenter.formatRelativeTime(time, time.plusMinutes(15)));
        assertEquals("3 jam lalu", presenter.formatRelativeTime(time, time.plusHours(3)));
        assertEquals("2 hari lalu", presenter.formatRelativeTime(time, time.plusDays(2)));
        assertEquals("9 Des 2026, 14.05", presenter.formatRelativeTime(time, time.plusDays(8)));

        ScanItem item = new ScanItem(1, "Botol plastik bening", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK,
                0.92, null, FeedbackStatus.NONE, null);
        assertEquals("Botol plastik bening, kategori Anorganik, keyakinan 92 persen", presenter.screenReaderSummary(item));

        for (ImageQuality quality : ImageQuality.values()) {
            assertFalse(presenter.imageQualityHint(quality).isBlank());
        }
        assertEquals("Dikenali AI", presenter.sourceLabel(ScanSource.AI_VISION));
        assertEquals("Dikenali AI (Teks)", presenter.sourceLabel(ScanSource.AI_TEXT));
        assertEquals("Dari Kamus", presenter.sourceLabel(ScanSource.DICTIONARY));
        assertEquals("Pilihan manual", presenter.sourceLabel(ScanSource.MANUAL));
        assertTrue(presenter.emptyHistoryMessage().contains("Belum ada riwayat"));

        assertEquals("scans/abc_t.jpg", presenter.thumbnailPath("scans/abc.jpg"));
        assertEquals("scans/abc.png", presenter.thumbnailPath("scans/abc.png"));
        assertNull(presenter.thumbnailPath(null));
    }
}
