package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;

/**
 * Satu benda sampah hasil klasifikasi di dalam sebuah {@link Scan}.
 */
public class ScanItem {

    private final int id;
    private final String label;
    private final WasteCategory category;
    private final WasteSubCategory subCategory;
    private final double confidence;
    private final String reason;
    private FeedbackStatus feedback;
    private WasteCategory correctedCategory;

    public ScanItem(
            int id,
            String label,
            WasteCategory category,
            WasteSubCategory subCategory,
            double confidence,
            String reason,
            FeedbackStatus feedback,
            WasteCategory correctedCategory
    ) {
        if (label == null || label.isBlank() || label.trim().length() > 60) {
            throw new ValidationException("Nama benda harus 1 sampai 60 karakter.");
        }
        if (category == null) {
            throw new ValidationException("Kategori sampah wajib diisi.");
        }
        if (subCategory != null && subCategory.parent() != category) {
            throw new ValidationException("Sub-kategori tidak sesuai dengan kategori utama.");
        }
        if (Double.isNaN(confidence) || confidence < 0.0 || confidence > 1.0) {
            throw new ValidationException("Nilai keyakinan harus berada di antara 0 dan 1.");
        }
        if (reason != null && reason.length() > 200) {
            throw new ValidationException("Alasan maksimal 200 karakter.");
        }
        if (feedback == null) {
            throw new ValidationException("Status umpan balik wajib diisi.");
        }
        if (feedback == FeedbackStatus.CORRECTED) {
            validateCorrectionCategory(category, correctedCategory);
        } else if (correctedCategory != null) {
            throw new ValidationException("Kategori koreksi hanya boleh diisi saat status CORRECTED.");
        }
        this.id = id;
        this.label = label.trim();
        this.category = category;
        this.subCategory = subCategory;
        this.confidence = confidence;
        this.reason = reason;
        this.feedback = feedback;
        this.correctedCategory = correctedCategory;
    }

    public int getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public WasteCategory getCategory() {
        return category;
    }

    public WasteSubCategory getSubCategory() {
        return subCategory;
    }

    public double getConfidence() {
        return confidence;
    }

    public String getReason() {
        return reason;
    }

    public FeedbackStatus getFeedback() {
        return feedback;
    }

    public WasteCategory getCorrectedCategory() {
        return correctedCategory;
    }

    public void confirm() {
        this.feedback = FeedbackStatus.CONFIRMED;
        this.correctedCategory = null;
    }

    public void correct(WasteCategory targetCategory) {
        validateCorrectionCategory(this.category, targetCategory);
        this.feedback = FeedbackStatus.CORRECTED;
        this.correctedCategory = targetCategory;
    }

    public boolean needsCaution() {
        return category == WasteCategory.B3 && ConfidenceBand.of(confidence) == ConfidenceBand.LOW;
    }

    public WasteCategory effectiveCategory() {
        return feedback == FeedbackStatus.CORRECTED ? correctedCategory : category;
    }

    private static void validateCorrectionCategory(WasteCategory original, WasteCategory corrected) {
        if (corrected == null) {
            throw new ValidationException("Pilih kategori yang benar.");
        }
        if (corrected == original) {
            throw new ValidationException("Kategori baru harus berbeda dari hasil sebelumnya.");
        }
    }
}
