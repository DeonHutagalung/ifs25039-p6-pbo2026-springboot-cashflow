package org.delcom.ifs25039springbootcashflow.domain.repository;

import org.delcom.ifs25039springbootcashflow.domain.entity.Role;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;

import java.util.Optional;

public interface IUserRepository extends IRepository<User, Integer> {

    Optional<User> findByUsername(String username) throws DomainException;

    User save(String username, String passwordHash, String fullName, Role role) throws DomainException;
}
