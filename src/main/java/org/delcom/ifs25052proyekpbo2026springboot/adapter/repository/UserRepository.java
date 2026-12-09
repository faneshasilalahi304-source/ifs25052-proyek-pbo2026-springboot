package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public class UserRepository extends InMemoryRepository<User, Integer> implements IUserRepository {

    private final AtomicInteger sequence = new AtomicInteger(1);

    public UserRepository() {
        super(User::getId);
    }

    @Override
    public User saveNew(String username, String passwordHash, String fullName, Role role) {
        User created = new User(sequence.getAndIncrement(), username, passwordHash, fullName, role, null);
        storage.add(created);
        return created;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        return storage.stream()
                .filter(user -> user.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }
}
