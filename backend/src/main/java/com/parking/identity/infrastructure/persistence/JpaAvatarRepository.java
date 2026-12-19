package com.parking.identity.infrastructure.persistence;

import com.parking.identity.domain.model.Avatar;
import com.parking.identity.domain.model.UserId;
import com.parking.identity.domain.repository.AvatarRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAvatarRepository implements AvatarRepository {

    private final SpringDataUserAvatarRepository jpa;

    public JpaAvatarRepository(SpringDataUserAvatarRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void save(UserId userId, Avatar avatar) {
        UserAvatarEntity entity = jpa.findById(userId.value())
            .map(existing -> {
                existing.apply(avatar);
                return existing;
            })
            .orElseGet(() -> new UserAvatarEntity(userId.value(), avatar));
        jpa.saveAndFlush(entity);
    }

    @Override
    public Optional<Avatar> find(UserId userId) {
        return jpa.findById(userId.value()).map(UserAvatarEntity::toDomain);
    }

    @Override
    public void delete(UserId userId) {
        jpa.deleteById(userId.value());
        jpa.flush();
    }
}
