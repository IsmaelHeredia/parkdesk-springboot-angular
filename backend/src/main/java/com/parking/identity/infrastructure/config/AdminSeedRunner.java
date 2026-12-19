package com.parking.identity.infrastructure.config;

import com.parking.identity.application.command.SeedAdminUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeedRunner.class);

    private final SeedAdminUseCase seed;
    private final String username;
    private final String password;

    public AdminSeedRunner(SeedAdminUseCase seed,
                           @Value("${app.admin.username:admin}") String username,
                           @Value("${app.admin.password:}") String password) {
        this.seed = seed;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (password == null || password.isBlank()) {
            log.warn("ADMIN_PASSWORD no está definida: no se crea el usuario administrador inicial.");
            return;
        }
        if (seed.execute(username, password)) {
            log.info("Se creó el usuario administrador '{}'. Deberá cambiar la contraseña al primer ingreso.",
                username.trim().toLowerCase());
        }
    }
}
