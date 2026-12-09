package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IDictionaryRepository;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Use case Kamus Sampah: pencarian berperingkat, lookup cepat, dan CRUD admin.
 */
public class DictionaryUseCase {

    private final IDictionaryRepository repository;
    private final Clock clock;

    public DictionaryUseCase(IDictionaryRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public List<DictionaryEntry> search(String query, WasteCategory categoryFilter, int limit) {
        String normQuery = normalize(query);
        List<DictionaryEntry> filtered = repository.findAll().stream()
                .filter(entry -> categoryFilter == null || entry.getCategory() == categoryFilter)
                .toList();

        if (normQuery.isEmpty()) {
            return filtered.stream()
                    .sorted(Comparator.comparing(DictionaryEntry::getName, String.CASE_INSENSITIVE_ORDER))
                    .limit(limit > 0 ? limit : Long.MAX_VALUE)
                    .toList();
        }

        return filtered.stream()
                .map(entry -> new ScoredEntry(entry, scoreEntry(entry, normQuery)))
                .filter(scored -> scored.score() > 0)
                .sorted(Comparator.comparingInt(ScoredEntry::score).reversed()
                        .thenComparing(scored -> scored.entry().getName(), String.CASE_INSENSITIVE_ORDER))
                .limit(limit > 0 ? limit : Long.MAX_VALUE)
                .map(ScoredEntry::entry)
                .toList();
    }

    public Optional<DictionaryEntry> lookup(String text) {
        String normQuery = normalize(text);
        if (normQuery.isEmpty()) {
            return Optional.empty();
        }
        return repository.findAll().stream()
                .map(entry -> new ScoredEntry(entry, scoreEntry(entry, normQuery)))
                .filter(scored -> scored.score() >= 50)
                .max(Comparator.comparingInt(ScoredEntry::score)
                        .thenComparing(scored -> scored.entry().getName(), Comparator.reverseOrder()))
                .map(ScoredEntry::entry);
    }

    public DictionaryEntry add(
            User actor,
            String name,
            List<String> aliases,
            WasteCategory category,
            WasteSubCategory subCategory,
            String tip
    ) {
        requireAdmin(actor);
        String nameKey = validateNameAndKey(name);
        if (repository.findByNameKey(nameKey).isPresent()) {
            throw new ValidationException("Nama sudah ada di kamus.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        DictionaryEntry draft = new DictionaryEntry(
                0, name, nameKey, cleanAliases(aliases), category, subCategory, cleanTip(tip), now, now);
        return repository.saveNew(draft);
    }

    public DictionaryEntry update(
            User actor,
            int id,
            String name,
            List<String> aliases,
            WasteCategory category,
            WasteSubCategory subCategory,
            String tip
    ) {
        requireAdmin(actor);
        DictionaryEntry existing = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Entri kamus tidak ditemukan."));
        String nameKey = validateNameAndKey(name);
        Optional<DictionaryEntry> duplicate = repository.findByNameKey(nameKey);
        if (duplicate.isPresent() && duplicate.get().getId() != id) {
            throw new ValidationException("Nama sudah ada di kamus.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        DictionaryEntry updated = new DictionaryEntry(
                id, name, nameKey, cleanAliases(aliases), category, subCategory, cleanTip(tip),
                existing.getCreatedAt(), now);
        return repository.save(updated);
    }

    public void remove(User actor, int id) {
        requireAdmin(actor);
        if (repository.findById(id).isEmpty()) {
            throw new EntityNotFoundException("Entri kamus tidak ditemukan.");
        }
        repository.deleteById(id);
    }

    static String normalize(String input) {
        if (input == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static void requireAdmin(User actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new ForbiddenException("Anda tidak memiliki akses ke fitur ini.");
        }
    }

    private static String validateNameAndKey(String name) {
        String key = normalize(name);
        if (key.isEmpty()) {
            throw new ValidationException("Nama kamus harus antara 2 sampai 80 karakter.");
        }
        return key;
    }

    private static List<String> cleanAliases(List<String> aliases) {
        if (aliases == null) {
            return List.of();
        }
        return aliases.stream()
                .filter(a -> a != null && !a.isBlank())
                .map(String::trim)
                .toList();
    }

    private static String cleanTip(String tip) {
        if (tip == null || tip.isBlank()) {
            return null;
        }
        return tip.trim();
    }

    private static int scoreEntry(DictionaryEntry entry, String normQuery) {
        String normName = normalize(entry.getName());
        List<String> normAliases = entry.getAliases().stream()
                .map(DictionaryUseCase::normalize)
                .toList();

        if (normName.equals(normQuery)) {
            return 100;
        }
        if (normAliases.contains(normQuery)) {
            return 90;
        }
        if (normName.startsWith(normQuery) || normAliases.stream().anyMatch(a -> a.startsWith(normQuery))) {
            return 70;
        }
        if (normName.contains(normQuery) || normAliases.stream().anyMatch(a -> a.contains(normQuery))) {
            return 50;
        }
        if (matchesFuzzyToken(normName, normQuery) || normAliases.stream().anyMatch(a -> matchesFuzzyToken(a, normQuery))) {
            return 30;
        }
        return 0;
    }

    private static boolean matchesFuzzyToken(String target, String query) {
        String[] targetTokens = target.split(" ");
        String[] queryTokens = query.split(" ");
        for (String qt : queryTokens) {
            for (String tt : targetTokens) {
                if (levenshtein(qt, tt) <= 2) {
                    return true;
                }
            }
        }
        return false;
    }

    static int levenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            dp[0][j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost);
            }
        }
        return dp[a.length()][b.length()];
    }

    private record ScoredEntry(DictionaryEntry entry, int score) {
    }
}
