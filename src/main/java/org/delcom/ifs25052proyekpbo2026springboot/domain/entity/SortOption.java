package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import java.util.Comparator;

/**
 * Pilihan urutan daftar riwayat pindai sampah.
 */
public enum SortOption {
    NEWEST("Terbaru", Comparator.comparing(Scan::getCreatedAt).reversed()
            .thenComparing(Comparator.comparingInt(Scan::getId).reversed())),
    OLDEST("Terlama", Comparator.comparing(Scan::getCreatedAt)
            .thenComparingInt(Scan::getId)),
    CATEGORY("Kategori", Comparator.comparing((Scan scan) -> scan.primaryCategory()
                    .map(Enum::ordinal).orElse(Integer.MAX_VALUE))
            .thenComparing(Scan::getCreatedAt, Comparator.reverseOrder())),
    CONFIDENCE_ASC("Keyakinan Terendah", Comparator.comparingDouble(Scan::minConfidence)
            .thenComparing(Scan::getCreatedAt, Comparator.reverseOrder())),
    CONFIDENCE_DESC("Keyakinan Tertinggi", Comparator.comparingDouble(Scan::maxConfidence).reversed()
            .thenComparing(Scan::getCreatedAt, Comparator.reverseOrder()));

    private final String label;
    private final Comparator<Scan> comparator;

    SortOption(String label, Comparator<Scan> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String getLabel() {
        return label;
    }

    public Comparator<Scan> getComparator() {
        return comparator;
    }
}
