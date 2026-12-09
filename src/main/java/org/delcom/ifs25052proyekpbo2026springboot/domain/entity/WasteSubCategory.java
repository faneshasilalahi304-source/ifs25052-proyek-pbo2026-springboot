package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

/**
 * Sub-kategori terperinci dari setiap {@link WasteCategory}.
 */
public enum WasteSubCategory {
    SISA_MAKANAN(WasteCategory.ORGANIK, "Sisa Makanan", true),
    DAUN_RANTING(WasteCategory.ORGANIK, "Daun & Ranting", true),
    PLASTIK(WasteCategory.ANORGANIK, "Plastik", true),
    KERTAS(WasteCategory.ANORGANIK, "Kertas & Kardus", true),
    LOGAM(WasteCategory.ANORGANIK, "Logam & Kaleng", true),
    KACA(WasteCategory.ANORGANIK, "Kaca", true),
    KEMASAN_KOMPOSIT(WasteCategory.ANORGANIK, "Kemasan Komposit", false),
    BATERAI(WasteCategory.B3, "Baterai", false),
    ELEKTRONIK(WasteCategory.B3, "Elektronik", false),
    LAMPU(WasteCategory.B3, "Lampu", false),
    OBAT_KIMIA(WasteCategory.B3, "Obat & Bahan Kimia", false),
    POPOK_PEMBALUT(WasteCategory.RESIDU, "Popok & Pembalut", false),
    RESIDU_LAIN(WasteCategory.RESIDU, "Residu Lainnya", false);

    private final WasteCategory parent;
    private final String label;
    private final boolean recyclable;

    WasteSubCategory(WasteCategory parent, String label, boolean recyclable) {
        this.parent = parent;
        this.label = label;
        this.recyclable = recyclable;
    }

    public WasteCategory parent() {
        return parent;
    }

    public String getLabel() {
        return label;
    }

    public boolean isRecyclable() {
        return recyclable;
    }
}
