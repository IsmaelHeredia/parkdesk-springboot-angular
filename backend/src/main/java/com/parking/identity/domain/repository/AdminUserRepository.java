package com.parking.identity.domain.repository;

import com.parking.identity.domain.model.AdminUser;
import com.parking.identity.domain.model.UserId;
import java.util.Optional;

public interface AdminUserRepository {

    AdminUser save(AdminUser user);

    Optional<AdminUser> findById(UserId id);

    Optional<AdminUser> findByUsername(String normalizedUsername);

    boolean existsAny();
}
