package org.delcom.ifs25039springbootcashflow.adapter.repository;

import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Implementasi generik in-memory (untuk unit test; runtime memakai JDBC). */
public abstract class InMemoryRepository<T> implements IRepository<T, Integer> {

    protected final Map<Integer, T> store = new LinkedHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger();

    protected abstract Integer idOf(T entity);

    protected abstract void assignId(T entity, int id);

    protected abstract String entityName();

    @Override
    public synchronized T save(T entity) {
        assignId(entity, sequence.incrementAndGet());
        store.put(idOf(entity), entity);
        return entity;
    }

    @Override
    public synchronized T update(T entity) throws DomainException {
        Integer id = idOf(entity);
        if (!store.containsKey(id)) {
            throw new EntityNotFoundException(entityName(), id);
        }
        store.put(id, entity);
        return entity;
    }

    @Override
    public synchronized Optional<T> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public synchronized void deleteById(Integer id) throws DomainException {
        if (store.remove(id) == null) {
            throw new EntityNotFoundException(entityName(), id);
        }
    }
}
