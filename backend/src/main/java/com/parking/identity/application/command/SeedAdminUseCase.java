package com.parking.identity.application.command;

import com.parking.identity.application.port.PasswordHasher;
import com.parking.identity.domain.model.AdminUser;
import com.parking.identity.domain.model.Username;
import com.parking.identity.domain.repository.AdminUserRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeedAdminUseCase {

    private final AdminUserRepository users;
    private final PasswordHasher hasher;
    private final Clock clock;

    public SeedAdminUseCase(AdminUserRepository users, PasswordHasher hasher, Clock clock) {
        this.users = users;
        this.hasher = hasher;
        this.clock = clock;
    }

    @Transactional
    public boolean execute(String username, String rawPassword) {
        if (users.existsAny()) {
            return false;
        }
        users.save(AdminUser.create(Username.of(username), hasher.hash(rawPassword), true, clock.instant()));
        return true;
    }
}
