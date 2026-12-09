package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Agregat hasil satu sesi pemindaian sampah (foto, pencarian teks, atau input manual).
 */
public class Scan {

    private final int id;
    private final int userId;
    private final String imagePath;
    private final ScanSource source;
    private final ScanStatus status;
    private final String note;
    private final List<ScanItem> items;
    private final LocalDateTime createdAt;

    public Scan(
            int id,
            int userId,
            String imagePath,
            ScanSource source,
            ScanStatus status,
            String note,
            List<ScanItem> items,
            LocalDateTime createdAt
    ) {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid.");
        }
        if (source == null) {
            throw new ValidationException("Sumber pindai wajib diisi.");
        }
        if (status == null) {
            throw new ValidationException("Status pindai wajib diisi.");
        }
        if (note != null && note.length() > 200) {
            throw new ValidationException("Catatan maksimal 200 karakter.");
        }
        if (items == null) {
            throw new ValidationException("Daftar benda tidak boleh null.");
        }
        if (status == ScanStatus.CLASSIFIED && (items.isEmpty() || items.size() > 5)) {
            throw new ValidationException("Pindai terklasifikasi harus memiliki 1 sampai 5 benda.");
        }
        if (status == ScanStatus.NOT_WASTE && !items.isEmpty()) {
            throw new ValidationException("Pindai bukan sampah tidak boleh memiliki benda.");
        }
        if (createdAt == null) {
            throw new ValidationException("Waktu pembuatan pindai wajib diisi.");
        }
        this.id = id;
        this.userId = userId;
        this.imagePath = imagePath;
        this.source = source;
        this.status = status;
        this.note = note;
        this.items = List.copyOf(items);
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public int getUserId() {
        return userId;
    }

    public String getImagePath() {
        return imagePath;
    }

    public ScanSource getSource() {
        return source;
    }

    public ScanStatus getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public List<ScanItem> getItems() {
        return items;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public Optional<WasteCategory> primaryCategory() {
        if (items.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(items.get(0).effectiveCategory());
    }

    public double maxConfidence() {
        return items.stream().mapToDouble(ScanItem::getConfidence).max().orElse(0.0);
    }

    public double minConfidence() {
        return items.stream().mapToDouble(ScanItem::getConfidence).min().orElse(0.0);
    }

    public boolean needsReview() {
        return items.stream().anyMatch(item ->
                ConfidenceBand.of(item.getConfidence()) == ConfidenceBand.LOW
                        || item.getFeedback() == FeedbackStatus.CORRECTED);
    }
}
