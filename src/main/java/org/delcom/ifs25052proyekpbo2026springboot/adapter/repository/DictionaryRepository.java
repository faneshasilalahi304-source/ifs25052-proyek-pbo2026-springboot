package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IDictionaryRepository;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class DictionaryRepository extends InMemoryRepository<DictionaryEntry, Integer> implements IDictionaryRepository {

    private final AtomicInteger sequence = new AtomicInteger(1);

    public DictionaryRepository() {
        super(DictionaryEntry::getId);
    }

    @Override
    public DictionaryEntry saveNew(DictionaryEntry draft) {
        DictionaryEntry created = new DictionaryEntry(
                sequence.getAndIncrement(),
                draft.getName(),
                draft.getNameKey(),
                draft.getAliases(),
                draft.getCategory(),
                draft.getSubCategory(),
                draft.getTip(),
                draft.getCreatedAt(),
                draft.getUpdatedAt()
        );
        storage.add(created);
        return created;
    }

    @Override
    public Optional<DictionaryEntry> findByNameKey(String nameKey) {
        return storage.stream()
                .filter(entry -> entry.getNameKey().equals(nameKey))
                .findFirst();
    }

    @Override
    public long count() {
        return storage.size();
    }
}
