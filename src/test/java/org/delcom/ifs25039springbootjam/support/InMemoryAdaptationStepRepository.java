package org.delcom.ifs25039springbootjam.support;

import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.repository.IAdaptationStepRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Implementasi repository AdaptationStep di memori untuk unit test. */
public class InMemoryAdaptationStepRepository implements IAdaptationStepRepository {

    private final Map<Integer, AdaptationStep> store = new LinkedHashMap<>();
    private final AtomicInteger seq = new AtomicInteger(1);

    @Override
    public AdaptationStep save(AdaptationStep entity) {
        int id = entity.getId() == null ? seq.getAndIncrement() : entity.getId();
        AdaptationStep copy = new AdaptationStep(id, entity.getTripId(), entity.getUserId(),
                entity.getDayNumber(), entity.getType(), entity.getTime(), entity.getNote(),
                entity.isDone(), entity.getProofPath(), entity.getCreatedAt());
        store.put(id, copy);
        return copy;
    }

    public void saveRaw(AdaptationStep entity) {
        store.put(entity.getId(), entity);
    }

    @Override
    public AdaptationStep update(AdaptationStep entity) throws EntityNotFoundException {
        if (entity.getId() == null || !store.containsKey(entity.getId())) {
            throw new EntityNotFoundException("Langkah Adaptasi", entity.getId());
        }
        return save(entity);
    }

    @Override
    public Optional<AdaptationStep> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<AdaptationStep> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<AdaptationStep> findByTripId(int tripId) throws DomainException {
        return findBy(s -> s.getTripId() == tripId);
    }

    @Override
    public List<AdaptationStep> findByUserId(int userId) throws DomainException {
        return findBy(s -> s.getUserId() == userId);
    }

    @Override
    public void deleteByTripId(int tripId) {
        store.values().removeIf(s -> s.getTripId() == tripId);
    }

    @Override
    public void deleteById(Integer id) {
        store.remove(id);
    }
}
