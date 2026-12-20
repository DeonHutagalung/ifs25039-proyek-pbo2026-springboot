package org.delcom.ifs25039springbootjam.support;

import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.repository.ITripRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Implementasi repository Trip di memori untuk unit test domain dan use case. */
public class InMemoryTripRepository implements ITripRepository {

    private final Map<Integer, Trip> store = new LinkedHashMap<>();
    private final AtomicInteger seq = new AtomicInteger(1);

    @Override
    public Trip save(Trip entity) {
        int id = entity.getId() == null ? seq.getAndIncrement() : entity.getId();
        Trip copy = new Trip(id, entity.getUserId(), entity.getTitle(), entity.getKind(),
                entity.getOriginZone(), entity.getDestZone(),
                entity.getDepartAt(), entity.getArriveAt(),
                entity.getUsualSleepTime(), entity.getUsualWakeTime(),
                entity.getShiftHours(), entity.getImagePath(), entity.getUpdatedAt());
        store.put(id, copy);
        return copy;
    }

    @Override
    public Trip update(Trip entity) throws EntityNotFoundException {
        if (entity.getId() == null || !store.containsKey(entity.getId())) {
            throw new EntityNotFoundException("Rencana Trip", entity.getId());
        }
        return save(entity);
    }

    @Override
    public Optional<Trip> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Trip> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Trip> findByUserId(int userId) throws DomainException {
        return findBy(t -> t.getUserId() == userId);
    }

    @Override
    public void deleteById(Integer id) {
        store.remove(id);
    }
}
