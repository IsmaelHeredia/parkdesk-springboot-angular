package com.parking.identity.infrastructure.web;

import com.parking.identity.application.command.LoginCommand;
import com.parking.identity.application.command.LoginUseCase;
import com.parking.identity.application.dto.LoginResult;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final LoginUseCase login;

    public AuthController(LoginUseCase login) {
        this.login = login;
    }

    @PostMapping("/login")
    public LoginResult login(@Valid @RequestBody LoginRequest request) {
        return login.execute(new LoginCommand(request.username(), request.password()));
    }
}
