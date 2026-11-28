package org.delcom.ifs25039springbootcashflow.adapter.repository;

import org.delcom.ifs25039springbootcashflow.domain.entity.Role;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;

import java.util.Optional;

public class UserRepository extends InMemoryRepository<User> implements IUserRepository {

    @Override
    public synchronized User save(String username, String passwordHash, String fullName, Role role)
            throws DomainException {
        if (findByUsername(username).isPresent()) {
            throw new ValidationException("Username sudah dipakai");
        }
        return save(new User(null, username, passwordHash, fullName, role, null));
    }

    @Override
    public synchronized Optional<User> findByUsername(String username) {
        return store.values().stream().filter(u -> u.getUsername().equals(username)).findFirst();
    }

    @Override
    protected Integer idOf(User entity) {
        return entity.getId();
    }

    @Override
    protected void assignId(User entity, int id) {
        entity.setId(id);
    }

    @Override
    protected String entityName() {
        return "Pengguna";
    }
}
