package org.delcom.ifs25052proyekpbo2026springboot.domain.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;

import java.util.Optional;

public interface IUserRepository extends IRepository<User, Integer> {

    User saveNew(String username, String passwordHash, String fullName, Role role);

    Optional<User> findByUsername(String username);
}
