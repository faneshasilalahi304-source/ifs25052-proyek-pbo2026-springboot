package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.DictionaryRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DictionaryUseCaseTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
    private static final User ADMIN = new User(1, "admin", "h", "Admin", Role.ADMIN, null);
    private static final User REGULAR = new User(2, "sari", "h", "Sari", Role.USER, null);

    private DictionaryUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new DictionaryUseCase(new DictionaryRepository(), CLOCK);
    }

    @Test
    void searchRankingAndLookupWork() {
        useCase.add(ADMIN, "Botol Plastik Bening", List.of("botol pet", "wadah minum"), WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, "  Bilas dan remas  ");
        useCase.add(ADMIN, "Botol Kaca Sirup", List.of("beling sirup"), WasteCategory.ANORGANIK, WasteSubCategory.KACA, "   ");
        useCase.add(ADMIN, "Kardus Paket", null, WasteCategory.ANORGANIK, WasteSubCategory.KERTAS, null);
        useCase.add(ADMIN, "Baterai Bekas", Arrays.asList("batu baterai", " ", null), WasteCategory.B3, WasteSubCategory.BATERAI, "Isolasi kutub");

        // Empty query returns all sorted by name; limit 0 returns all
        List<DictionaryEntry> all = useCase.search("", null, 0);
        assertEquals(4, all.size());
        assertEquals("Baterai Bekas", all.get(0).getName());
        assertEquals(2, useCase.search("botol", null, 0).size());

        // Category filter + limit
        List<DictionaryEntry> b3Only = useCase.search(null, WasteCategory.B3, 1);
        assertEquals(1, b3Only.size());
        assertEquals("Baterai Bekas", b3Only.get(0).getName());

        // Exact name (100) vs prefix name (70) vs prefix alias (70)
        List<DictionaryEntry> exactName = useCase.search("Botol Plastik Bening!", null, 10);
        assertEquals("Botol Plastik Bening", exactName.get(0).getName());
        assertEquals("Kardus Paket", useCase.search("kardus", null, 5).get(0).getName());

        // Exact alias (90)
        assertEquals("Botol Plastik Bening", useCase.search("botol pet", null, 5).get(0).getName());

        // Prefix alias (70) & contains name/alias (50)
        assertEquals("Botol Kaca Sirup", useCase.search("beling", null, 5).get(0).getName());
        assertEquals("Baterai Bekas", useCase.search("batu", null, 5).get(0).getName());
        assertEquals("Kardus Paket", useCase.search("paket", null, 5).get(0).getName());
        assertEquals("Botol Plastik Bening", useCase.search("minum", null, 5).get(0).getName());

        // Lookup tie-break on score 50
        useCase.add(ADMIN, "Gelas Plastik", List.of(), WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, null);
        assertTrue(useCase.lookup("plastik").isPresent());

        // Fuzzy Levenshtein <= 2 (30) on name and alias
        assertEquals("Kardus Paket", useCase.search("karduz", null, 5).get(0).getName());
        assertEquals("Botol Kaca Sirup", useCase.search("sirupp", null, 5).get(0).getName());

        // Lookup requires score >= 50
        assertTrue(useCase.lookup("").isEmpty());
        assertTrue(useCase.lookup("karduz").isEmpty());
        assertEquals("Botol Plastik Bening", useCase.lookup("botol pet").orElseThrow().getName());
        assertTrue(useCase.search("zzzzzzzzzz", null, 5).isEmpty());
    }

    @Test
    void adminCrudAndAuthorizationRules() {
        assertThrows(ForbiddenException.class, () -> useCase.add(null, "Daun", List.of(), WasteCategory.ORGANIK, null, null));
        assertThrows(ForbiddenException.class, () -> useCase.add(REGULAR, "Daun", List.of(), WasteCategory.ORGANIK, null, null));
        assertThrows(ValidationException.class, () -> useCase.add(ADMIN, "!!!", List.of(), WasteCategory.ORGANIK, null, null));

        DictionaryEntry added = useCase.add(ADMIN, "Daun Kering", List.of("dedaunan"), WasteCategory.ORGANIK, WasteSubCategory.DAUN_RANTING, "Komposkan");
        assertThrows(ValidationException.class, () -> useCase.add(ADMIN, "Daun-Kering", List.of(), WasteCategory.ORGANIK, null, null));

        DictionaryEntry other = useCase.add(ADMIN, "Kaleng Soda", List.of(), WasteCategory.ANORGANIK, WasteSubCategory.LOGAM, null);
        assertNull(other.getTip());

        // Update same name OK, new unique name OK, duplicate other name fails, missing ID fails
        DictionaryEntry updated = useCase.update(ADMIN, added.getId(), "Daun Kering", List.of("daun gugur"), WasteCategory.ORGANIK, WasteSubCategory.DAUN_RANTING, "Tutup komposter");
        assertEquals(List.of("daun gugur"), updated.getAliases());
        DictionaryEntry renamed = useCase.update(ADMIN, added.getId(), "Daun Kering Bersih", List.of(), WasteCategory.ORGANIK, WasteSubCategory.DAUN_RANTING, null);
        assertEquals("Daun Kering Bersih", renamed.getName());

        assertThrows(ValidationException.class, () -> useCase.update(ADMIN, added.getId(), "Kaleng Soda", List.of(), WasteCategory.ORGANIK, null, null));
        assertThrows(EntityNotFoundException.class, () -> useCase.update(ADMIN, 999, "Baru", List.of(), WasteCategory.ORGANIK, null, null));
        assertThrows(EntityNotFoundException.class, () -> useCase.remove(ADMIN, 999));

        useCase.remove(ADMIN, other.getId());
        assertEquals(1, useCase.search("", null, 0).size());
    }
}
