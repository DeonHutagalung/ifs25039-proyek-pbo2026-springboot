package org.delcom.ifs25039springbootjam.domain.repository;

import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;

import java.util.Optional;

/** Port repository untuk entitas User. */
public interface IUserRepository extends IRepository<User, Integer> {

    Optional<User> findByUsername(String username) throws DomainException;

    User save(String username, String passwordHash, String fullName, Role role) throws DomainException;
}
