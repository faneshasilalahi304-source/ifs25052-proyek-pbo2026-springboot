package org.delcom.ifs25052proyekpbo2026springboot.domain.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;

import java.util.Optional;

public interface IDictionaryRepository extends IRepository<DictionaryEntry, Integer> {

    DictionaryEntry saveNew(DictionaryEntry draft);

    Optional<DictionaryEntry> findByNameKey(String nameKey);

    long count();
}
