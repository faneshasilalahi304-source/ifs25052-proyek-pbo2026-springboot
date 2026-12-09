package org.delcom.ifs25052proyekpbo2026springboot.adapter.presenter;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ConfidenceBand;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ImageQuality;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Presenter pemformatan teks tampilan untuk hasil pindai, waktu, dan aksesibilitas.
 */
public class ScanPresenter {

    private static final Locale ID_LOCALE = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", ID_LOCALE);

    public String formatConfidencePercent(double confidence) {
        return Math.round(confidence * 100.0) + "%";
    }

    public String confidenceLabel(double confidence) {
        return switch (ConfidenceBand.of(confidence)) {
            case HIGH -> "Yakin";
            case MEDIUM -> "Cukup yakin";
            case LOW -> "Tidak yakin";
        };
    }

    public String formatConfidenceWithLabel(double confidence) {
        return formatConfidencePercent(confidence) + " (" + confidenceLabel(confidence) + ")";
    }

    public String formatDateTime(LocalDateTime dateTime) {
        return DATE_TIME_FMT.format(dateTime);
    }

    public String formatRelativeTime(LocalDateTime time, LocalDateTime now) {
        long minutes = Duration.between(time, now).toMinutes();
        if (minutes < 1) {
            return "Baru saja";
        }
        if (minutes < 60) {
            return minutes + " menit lalu";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " jam lalu";
        }
        long days = hours / 24;
        if (days < 7) {
            return days + " hari lalu";
        }
        return formatDateTime(time);
    }

    public String screenReaderSummary(ScanItem item) {
        long pct = Math.round(item.getConfidence() * 100.0);
        return item.getLabel() + ", kategori " + item.effectiveCategory().getLabel() + ", keyakinan " + pct + " persen";
    }

    public String imageQualityHint(ImageQuality quality) {
        return switch (quality) {
            case BLUR -> "Foto terlihat buram. Pegang kamera lebih stabil dan pastikan fokus tepat ke benda.";
            case DARK -> "Foto terlalu gelap. Coba pindah ke tempat yang lebih terang atau nyalakan lampu.";
            case NO_OBJECT -> "Benda sampah belum terlihat jelas. Dekatkan kamera ke satu benda di tengah bingkai.";
            case OK -> "Belum terdeteksi benda sampah pada foto. Coba arahkan kamera lebih dekat ke satu benda.";
        };
    }

    public String sourceLabel(ScanSource source) {
        return switch (source) {
            case AI_VISION -> "Dikenali AI";
            case AI_TEXT -> "Dikenali AI (Teks)";
            case DICTIONARY -> "Dari Kamus";
            case MANUAL -> "Pilihan manual";
        };
    }

    public String emptyHistoryMessage() {
        return "Belum ada riwayat. Yuk pindai sampah pertamamu.";
    }

    public String thumbnailPath(String imagePath) {
        if (imagePath == null || !imagePath.endsWith(".jpg")) {
            return imagePath;
        }
        return imagePath.substring(0, imagePath.length() - 4) + "_t.jpg";
    }
}
