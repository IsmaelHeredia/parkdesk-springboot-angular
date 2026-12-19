package com.parking.identity.infrastructure.persistence;

import com.parking.identity.domain.model.AdminUser;
import com.parking.identity.domain.model.UserId;
import com.parking.identity.domain.repository.AdminUserRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAdminUserRepository implements AdminUserRepository {

    private final SpringDataAppUserRepository jpa;

    public JpaAdminUserRepository(SpringDataAppUserRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public AdminUser save(AdminUser user) {
        AppUserEntity entity = jpa.findById(user.id().value())
            .map(existing -> {
                existing.apply(user);
                return existing;
            })
            .orElseGet(() -> AppUserEntity.from(user));
        return jpa.saveAndFlush(entity).toDomain();
    }

    @Override
    public Optional<AdminUser> findById(UserId id) {
        return jpa.findById(id.value()).map(AppUserEntity::toDomain);
    }

    @Override
    public Optional<AdminUser> findByUsername(String normalizedUsername) {
        return jpa.findByUsername(normalizedUsername).map(AppUserEntity::toDomain);
    }

    @Override
    public boolean existsAny() {
        return jpa.count() > 0;
    }
}
