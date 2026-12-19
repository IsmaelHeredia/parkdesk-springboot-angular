package com.parking.identity.application.query;

import com.parking.identity.application.dto.ProfileView;
import com.parking.identity.domain.exception.UserNotFoundException;
import com.parking.identity.domain.model.Avatar;
import com.parking.identity.domain.model.UserId;
import com.parking.identity.domain.repository.AdminUserRepository;
import com.parking.identity.domain.repository.AvatarRepository;
import com.parking.shared.domain.exception.NotFoundException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileQueries {

    private final AdminUserRepository users;
    private final AvatarRepository avatars;

    public ProfileQueries(AdminUserRepository users, AvatarRepository avatars) {
        this.users = users;
        this.avatars = avatars;
    }

    @Transactional(readOnly = true)
    public ProfileView get(UUID userId) {
        return users.findById(new UserId(userId)).map(ProfileView::from).orElseThrow(UserNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public Avatar avatar(UUID userId) {
        return avatars.find(new UserId(userId))
            .orElseThrow(() -> new NotFoundException("No hay avatar cargado"));
    }
}
