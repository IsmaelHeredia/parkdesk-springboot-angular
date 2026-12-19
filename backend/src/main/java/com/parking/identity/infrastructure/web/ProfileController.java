package com.parking.identity.infrastructure.web;

import com.parking.identity.application.command.ProfileCommands;
import com.parking.identity.application.dto.LoginResult;
import com.parking.identity.application.dto.ProfileView;
import com.parking.identity.application.query.ProfileQueries;
import com.parking.identity.domain.exception.InvalidAvatarException;
import com.parking.identity.domain.model.Avatar;
import com.parking.identity.infrastructure.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.io.IOException;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileQueries queries;
    private final ProfileCommands commands;

    public ProfileController(ProfileQueries queries, ProfileCommands commands) {
        this.queries = queries;
        this.commands = commands;
    }

    @GetMapping
    public ProfileView get(@AuthenticationPrincipal AuthenticatedUser user) {
        return queries.get(user.id());
    }

    @PutMapping("/username")
    public ProfileView changeUsername(@AuthenticationPrincipal AuthenticatedUser user,
                                      @Valid @RequestBody ChangeUsernameRequest request) {
        return commands.changeUsername(user.id(), request.currentPassword(), request.newUsername());
    }

    @PutMapping("/password")
    public LoginResult changePassword(@AuthenticationPrincipal AuthenticatedUser user,
                                      @Valid @RequestBody ChangePasswordRequest request) {
        return commands.changePassword(user.id(), request.currentPassword(), request.newPassword());
    }

    @PutMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileView uploadAvatar(@AuthenticationPrincipal AuthenticatedUser user,
                                    @RequestParam("file") MultipartFile file) {
        try {
            return commands.setAvatar(user.id(), file.getBytes());
        } catch (IOException e) {
            throw new InvalidAvatarException("No se pudo leer la imagen");
        }
    }

    @DeleteMapping("/avatar")
    public ProfileView removeAvatar(@AuthenticationPrincipal AuthenticatedUser user) {
        return commands.removeAvatar(user.id());
    }

    @GetMapping("/avatar")
    public ResponseEntity<byte[]> avatar(@AuthenticationPrincipal AuthenticatedUser user) {
        Avatar avatar = queries.avatar(user.id());
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(avatar.contentType()))
            .cacheControl(CacheControl.noCache().cachePrivate())
            .body(avatar.data());
    }
}
