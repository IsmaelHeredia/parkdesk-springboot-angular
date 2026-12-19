package com.parking.identity.domain.repository;

import com.parking.identity.domain.model.Avatar;
import com.parking.identity.domain.model.UserId;
import java.util.Optional;

public interface AvatarRepository {

    void save(UserId userId, Avatar avatar);

    Optional<Avatar> find(UserId userId);

    void delete(UserId userId);
}
