package com.parking.identity.infrastructure.persistence;

import com.parking.identity.domain.model.Avatar;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "user_avatar")
public class UserAvatarEntity {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "content_type", nullable = false, length = 30)
    private String contentType;

    @Column(nullable = false)
    private byte[] data;

    protected UserAvatarEntity() {
    }

    UserAvatarEntity(UUID userId, Avatar avatar) {
        this.userId = userId;
        apply(avatar);
    }

    void apply(Avatar avatar) {
        this.contentType = avatar.contentType();
        this.data = avatar.data();
    }

    Avatar toDomain() {
        return new Avatar(data, contentType);
    }
}
