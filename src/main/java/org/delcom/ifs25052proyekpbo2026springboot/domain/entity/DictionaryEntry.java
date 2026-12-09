package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Entitas entri Kamus Sampah untuk pencarian teks dan fallback saat AI tidak tersedia.
 */
public class DictionaryEntry {

    private final int id;
    private final String name;
    private final String nameKey;
    private final List<String> aliases;
    private final WasteCategory category;
    private final WasteSubCategory subCategory;
    private final String tip;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public DictionaryEntry(
            int id,
            String name,
            String nameKey,
            List<String> aliases,
            WasteCategory category,
            WasteSubCategory subCategory,
            String tip,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        if (name == null || name.isBlank() || name.trim().length() < 2 || name.trim().length() > 80) {
            throw new ValidationException("Nama kamus harus antara 2 sampai 80 karakter.");
        }
        if (nameKey == null || nameKey.isBlank()) {
            throw new ValidationException("Kunci nama kamus wajib diisi.");
        }
        if (aliases == null || aliases.size() > 10) {
            throw new ValidationException("Alias maksimal 10 kata kunci.");
        }
        for (String alias : aliases) {
            if (alias == null || alias.isBlank() || alias.trim().length() > 60) {
                throw new ValidationException("Setiap alias harus 1 sampai 60 karakter.");
            }
        }
        if (category == null) {
            throw new ValidationException("Kategori sampah wajib diisi.");
        }
        if (subCategory != null && subCategory.parent() != category) {
            throw new ValidationException("Sub-kategori tidak sesuai dengan kategori utama.");
        }
        if (tip != null && tip.length() > 300) {
            throw new ValidationException("Tips maksimal 300 karakter.");
        }
        if (createdAt == null || updatedAt == null) {
            throw new ValidationException("Waktu pembuatan dan pembaruan wajib diisi.");
        }
        this.id = id;
        this.name = name.trim();
        this.nameKey = nameKey;
        this.aliases = aliases.stream().map(String::trim).toList();
        this.category = category;
        this.subCategory = subCategory;
        this.tip = tip;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNameKey() {
        return nameKey;
    }

    public List<String> getAliases() {
        return aliases;
    }

    public WasteCategory getCategory() {
        return category;
    }

    public WasteSubCategory getSubCategory() {
        return subCategory;
    }

    public String getTip() {
        return tip;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
