package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DictionaryEntryTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 10, 0);

    @Test
    void constructsValidEntry() {
        DictionaryEntry entry = new DictionaryEntry(
                1, "  Botol PET  ", "botol pet", List.of(" botol plastik ", "kemasan air"),
                WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, "Bilas dan remas", NOW, NOW);

        assertEquals(1, entry.getId());
        assertEquals("Botol PET", entry.getName());
        assertEquals("botol pet", entry.getNameKey());
        assertEquals(List.of("botol plastik", "kemasan air"), entry.getAliases());
        assertEquals(WasteCategory.ANORGANIK, entry.getCategory());
        assertEquals(WasteSubCategory.PLASTIK, entry.getSubCategory());
        assertEquals("Bilas dan remas", entry.getTip());
        assertEquals(NOW, entry.getCreatedAt());
        assertEquals(NOW, entry.getUpdatedAt());
    }

    @Test
    void validatesInvariants() {
        List<String> elevenAliases = List.of("a1", "a2", "a3", "a4", "a5", "a6", "a7", "a8", "a9", "a10", "a11");
        List<String> nullAlias = new ArrayList<>();
        nullAlias.add(null);

        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, null, "k", List.of(), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, " ", "k", List.of(), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "a", "k", List.of(), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "a".repeat(81), "k", List.of(), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", null, List.of(), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", " ", List.of(), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", null, WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", elevenAliases, WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", nullAlias, WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", List.of(" "), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", List.of("a".repeat(61)), WasteCategory.ORGANIK, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", List.of(), null, null, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", List.of(), WasteCategory.ORGANIK, WasteSubCategory.PLASTIK, null, NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", List.of(), WasteCategory.ORGANIK, null, "t".repeat(301), NOW, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", List.of(), WasteCategory.ORGANIK, null, null, null, NOW));
        assertThrows(ValidationException.class, () -> new DictionaryEntry(1, "Botol", "k", List.of(), WasteCategory.ORGANIK, null, null, NOW, null));
    }
}
