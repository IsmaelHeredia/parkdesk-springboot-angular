package com.parking.support;

import com.parking.identity.application.command.SeedAdminUseCase;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractPostgresIT {

    protected static final String ADMIN_USER = "admin";
    protected static final String ADMIN_PASSWORD = "Admin-Test-123";
    protected static final String JWT_SECRET = Base64.getEncoder().encodeToString(
        "test-secret-only-for-integration-tests-0123456789".getBytes(StandardCharsets.UTF_8));

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.security.jwt.secret", () -> JWT_SECRET);
        registry.add("app.security.bcrypt-strength", () -> 4);
        registry.add("app.admin.username", () -> ADMIN_USER);
        registry.add("app.admin.password", () -> ADMIN_PASSWORD);
    }

    @Autowired protected MockMvc mockMvc;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected SeedAdminUseCase seedAdmin;

    @BeforeEach
    void cleanDatabase() {
        jdbc.update("DELETE FROM parking_session");
        jdbc.update("DELETE FROM tariff_policy");
        jdbc.update("DELETE FROM business_profile");
        jdbc.update("DELETE FROM app_user");
        seedAdmin.execute(ADMIN_USER, ADMIN_PASSWORD);
    }
}
