package org.delcom.ifs25039springbootjam.support;

import org.delcom.ifs25039springbootjam.domain.entity.TimeEntry;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.repository.ITimeEntryRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Implementasi repository TimeEntry di memori untuk unit test. */
public class InMemoryTimeEntryRepository implements ITimeEntryRepository {

    private final Map<Integer, TimeEntry> store = new LinkedHashMap<>();
    private final AtomicInteger seq = new AtomicInteger(1);

    @Override
    public TimeEntry save(TimeEntry entry) {
        int id = entry.getId() == null ? seq.getAndIncrement() : entry.getId();
        TimeEntry copy = new TimeEntry(id, entry.getUserId(), entry.getKind(),
                entry.getTitle(), entry.getMinutes(), entry.getCreatedAt());
        store.put(id, copy);
        return copy;
    }

    public void saveRaw(TimeEntry entry) {
        store.put(entry.getId(), entry);
    }

    @Override
    public TimeEntry update(TimeEntry entry) throws DomainException {
        if (entry.getId() == null || !store.containsKey(entry.getId())) {
            throw new EntityNotFoundException("Catatan Waktu", entry.getId());
        }
        return save(entry);
    }

    @Override
    public Optional<TimeEntry> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<TimeEntry> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<TimeEntry> findByUserId(int userId) throws DomainException {
        return findBy(e -> e.getUserId() == userId);
    }

    @Override
    public void deleteById(Integer id) {
        store.remove(id);
    }
}
