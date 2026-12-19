package com.parking.identity.application.dto;

import com.parking.identity.domain.model.AdminUser;
import java.util.UUID;

public record ProfileView(UUID id, String username, boolean mustChangePassword,
                          boolean hasAvatar, long avatarVersion) {

    public static ProfileView from(AdminUser u) {
        return new ProfileView(u.id().value(), u.username().value(), u.mustChangePassword(),
            u.hasAvatar(), u.hasAvatar() ? u.avatarUpdatedAt().toEpochMilli() : 0L);
    }
}
