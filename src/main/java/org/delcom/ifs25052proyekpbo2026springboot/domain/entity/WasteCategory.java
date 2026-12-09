package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

/**
 * Kategori utama pemilahan sampah umum di Indonesia.
 */
public enum WasteCategory {
    ORGANIK("Organik", "Sampah mudah terurai seperti sisa makanan, daun, dan ranting."),
    ANORGANIK("Anorganik", "Sampah kemasan dan material seperti plastik, kertas, logam, kaca, dan komposit."),
    B3("B3 (Bahan Berbahaya & Beracun)", "Sampah mengandung bahan berbahaya seperti baterai, elektronik, lampu, dan obat."),
    RESIDU("Residu", "Sampah yang sulit didaur ulang seperti popok, pembalut, dan tisu kotor.");

    private final String label;
    private final String description;

    WasteCategory(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }
}
