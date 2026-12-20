package org.delcom.ifs25039springbootjam.support;

import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Implementasi repository User di memori untuk unit test domain dan use case. */
public class InMemoryUserRepository implements IUserRepository {

    private final Map<Integer, User> store = new LinkedHashMap<>();
    private final AtomicInteger seq = new AtomicInteger(1);

    @Override
    public User save(User entity) {
        int id = entity.getId() == null ? seq.getAndIncrement() : entity.getId();
        User copy = new User(id, entity.getUsername(), entity.getPasswordHash(), entity.getFullName(),
                entity.getRole(), entity.getPhotoPath(), entity.getChronotype(),
                entity.getMonthlyTarget(), entity.getWorkHoursPerMonth());
        store.put(id, copy);
        return copy;
    }

    @Override
    public User save(String username, String passwordHash, String fullName, Role role) {
        return save(new User(null, username, passwordHash, fullName, role, null));
    }

    @Override
    public User update(User entity) throws EntityNotFoundException {
        if (entity.getId() == null || !store.containsKey(entity.getId())) {
            throw new EntityNotFoundException("Pengguna", entity.getId());
        }
        return save(entity);
    }

    @Override
    public Optional<User> findById(Integer id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return store.values().stream()
                .filter(u -> u.getUsername().equals(username))
                .findFirst();
    }

    @Override
    public List<User> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void deleteById(Integer id) {
        store.remove(id);
    }
}
