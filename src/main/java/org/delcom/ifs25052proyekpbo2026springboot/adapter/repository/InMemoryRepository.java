package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Implementasi generik {@link IRepository} berbasis memori untuk unit test cepat.
 */
public class InMemoryRepository<T, ID> implements IRepository<T, ID> {

    protected final List<T> storage = new ArrayList<>();
    private final Function<T, ID> idExtractor;

    public InMemoryRepository(Function<T, ID> idExtractor) {
        this.idExtractor = idExtractor;
    }

    @Override
    public T save(T entity) {
        ID entityId = idExtractor.apply(entity);
        for (int i = 0; i < storage.size(); i++) {
            if (idExtractor.apply(storage.get(i)).equals(entityId)) {
                storage.set(i, entity);
                return entity;
            }
        }
        storage.add(entity);
        return entity;
    }

    @Override
    public Optional<T> findById(ID id) {
        return storage.stream()
                .filter(item -> idExtractor.apply(item).equals(id))
                .findFirst();
    }

    @Override
    public List<T> findAll() {
        return Collections.unmodifiableList(storage);
    }

    @Override
    public void deleteById(ID id) {
        storage.removeIf(item -> idExtractor.apply(item).equals(id));
    }
}
