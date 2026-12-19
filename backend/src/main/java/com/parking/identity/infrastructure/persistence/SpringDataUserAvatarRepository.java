package com.parking.identity.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataUserAvatarRepository extends JpaRepository<UserAvatarEntity, UUID> {}
