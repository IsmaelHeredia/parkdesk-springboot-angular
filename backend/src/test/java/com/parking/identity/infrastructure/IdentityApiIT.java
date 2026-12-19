package com.parking.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.parking.support.AbstractPostgresIT;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

class IdentityApiIT extends AbstractPostgresIT {

    private static final String LOGIN = "/api/auth/login";
    private static final String PROFILE = "/api/profile";
    private static final String PROTECTED = "/api/parking/sessions/active";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private String token() throws Exception {
        String json = login(ADMIN_USER, ADMIN_PASSWORD).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private static RequestPostProcessor bearer(String token) {
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }

    private ResultActions putJson(String path, String token, String body) throws Exception {
        return mockMvc.perform(put(path).with(bearer(token)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions uploadAvatar(String token, String filename, String contentType, byte[] bytes)
            throws Exception {
        return mockMvc.perform(multipart(HttpMethod.PUT, PROFILE + "/avatar")
            .file(new MockMultipartFile("file", filename, contentType, bytes))
            .with(bearer(token)));
    }

    private String forgedToken(SecretKey key, Instant issuedAt, Instant expiresAt, int version) {
        UUID id = jdbc.queryForObject("SELECT id FROM app_user WHERE username = 'admin'", UUID.class);
        return Jwts.builder().subject(id.toString()).claim("tv", version)
            .issuedAt(Date.from(issuedAt)).expiration(Date.from(expiresAt)).signWith(key).compact();
    }

    @Test
    @DisplayName("el seed crea el admin: loguea, debe cambiar la contraseña y el token abre la API")
    void loginOk() throws Exception {
        login(ADMIN_USER, ADMIN_PASSWORD)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.expiresAt").exists())
            .andExpect(jsonPath("$.profile.username").value("admin"))
            .andExpect(jsonPath("$.profile.mustChangePassword").value(true))
            .andExpect(jsonPath("$.profile.hasAvatar").value(false));

        mockMvc.perform(get(PROTECTED).with(bearer(token()))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("usuario inexistente y contraseña incorrecta dan el mismo 401")
    void loginInvalido() throws Exception {
        String a = login("nadie", "lo-que-sea-123").andExpect(status().isUnauthorized())
            .andReturn().getResponse().getContentAsString();
        String b = login(ADMIN_USER, "otra-clave-123").andExpect(status().isUnauthorized())
            .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<String>read(a, "$.detail")).isEqualTo(JsonPath.<String>read(b, "$.detail"));
    }

    @Test
    @DisplayName("datos vacíos: 400")
    void loginSinDatos() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("5 intentos fallidos bloquean la cuenta, incluso con la contraseña correcta")
    void bloqueo() throws Exception {
        for (int i = 0; i < 4; i++) {
            login(ADMIN_USER, "incorrecta-123").andExpect(status().isUnauthorized());
        }
        login(ADMIN_USER, "incorrecta-123")
            .andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"));

        login(ADMIN_USER, ADMIN_PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("sin token, con basura, con otra firma o vencido: 401")
    void tokensInvalidos() throws Exception {
        mockMvc.perform(get(PROTECTED)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(PROFILE)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(PROTECTED).with(bearer("esto.no.es.un.jwt"))).andExpect(status().isUnauthorized());

        Instant now = Instant.now();
        SecretKey otherKey = Keys.hmacShaKeyFor(new byte[48]);
        mockMvc.perform(get(PROTECTED).with(bearer(
            forgedToken(otherKey, now, now.plus(Duration.ofHours(1)), 0)))).andExpect(status().isUnauthorized());

        SecretKey realKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(JWT_SECRET));
        mockMvc.perform(get(PROTECTED).with(bearer(
            forgedToken(realKey, now.minus(Duration.ofHours(2)), now.minus(Duration.ofHours(1)), 0))))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get(PROTECTED).with(bearer(
            forgedToken(realKey, now, now.plus(Duration.ofHours(1)), 0)))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("cambiar la contraseña: valida, invalida el token viejo y entrega uno nuevo")
    void cambioDePassword() throws Exception {
        String oldToken = token();
        String nueva = "Nueva-clave-456";

        putJson(PROFILE + "/password", oldToken,
            "{\"currentPassword\":\"incorrecta\",\"newPassword\":\"" + nueva + "\"}")
            .andExpect(status().isUnprocessableEntity());
        putJson(PROFILE + "/password", oldToken,
            "{\"currentPassword\":\"" + ADMIN_PASSWORD + "\",\"newPassword\":\"corta1\"}")
            .andExpect(status().isUnprocessableEntity());
        putJson(PROFILE + "/password", oldToken,
            "{\"currentPassword\":\"" + ADMIN_PASSWORD + "\",\"newPassword\":\"" + ADMIN_PASSWORD + "\"}")
            .andExpect(status().isUnprocessableEntity());

        String json = putJson(PROFILE + "/password", oldToken,
            "{\"currentPassword\":\"" + ADMIN_PASSWORD + "\",\"newPassword\":\"" + nueva + "\"}")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profile.mustChangePassword").value(false))
            .andReturn().getResponse().getContentAsString();
        String newToken = JsonPath.read(json, "$.token");

        mockMvc.perform(get(PROFILE).with(bearer(oldToken))).andExpect(status().isUnauthorized());
        mockMvc.perform(get(PROFILE).with(bearer(newToken))).andExpect(status().isOk());
        login(ADMIN_USER, ADMIN_PASSWORD).andExpect(status().isUnauthorized());
        login(ADMIN_USER, nueva).andExpect(status().isOk());
    }

    @Test
    @DisplayName("cambiar el usuario: pide la contraseña, normaliza y valida el formato")
    void cambioDeUsuario() throws Exception {
        String token = token();

        putJson(PROFILE + "/username", token,
            "{\"currentPassword\":\"incorrecta\",\"newUsername\":\"caja.norte\"}")
            .andExpect(status().isUnprocessableEntity());
        putJson(PROFILE + "/username", token,
            "{\"currentPassword\":\"" + ADMIN_PASSWORD + "\",\"newUsername\":\"con espacio\"}")
            .andExpect(status().isUnprocessableEntity());

        putJson(PROFILE + "/username", token,
            "{\"currentPassword\":\"" + ADMIN_PASSWORD + "\",\"newUsername\":\"Caja.Norte\"}")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("caja.norte"));

        login("caja.norte", ADMIN_PASSWORD).andExpect(status().isOk());
        login(ADMIN_USER, ADMIN_PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("contraseña actual incorrecta repetida también bloquea la cuenta")
    void bloqueoPorPerfil() throws Exception {
        String token = token();
        for (int i = 0; i < 5; i++) {
            putJson(PROFILE + "/username", token,
                "{\"currentPassword\":\"incorrecta\",\"newUsername\":\"otro.usuario\"}");
        }
        login(ADMIN_USER, ADMIN_PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("sube, descarga y borra el avatar")
    void avatarCompleto() throws Exception {
        String token = token();

        mockMvc.perform(get(PROFILE + "/avatar").with(bearer(token))).andExpect(status().isNotFound());

        uploadAvatar(token, "foto.png", "image/png", PNG)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.hasAvatar").value(true))
            .andExpect(jsonPath("$.avatarVersion").isNumber());

        mockMvc.perform(get(PROFILE + "/avatar").with(bearer(token)))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/png"))
            .andExpect(content().bytes(PNG));

        mockMvc.perform(delete(PROFILE + "/avatar").with(bearer(token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.hasAvatar").value(false));
        mockMvc.perform(get(PROFILE + "/avatar").with(bearer(token))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("rechaza archivos que no son imagen aunque declaren image/png, y los de más de 512 KB")
    void avatarInvalido() throws Exception {
        String token = token();

        uploadAvatar(token, "falso.png", "image/png", "no soy una imagen".getBytes())
            .andExpect(status().isUnprocessableEntity());
        uploadAvatar(token, "dibujo.svg", "image/svg+xml", "<svg></svg>".getBytes())
            .andExpect(status().isUnprocessableEntity());

        byte[] big = new byte[513 * 1024];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        uploadAvatar(token, "grande.png", "image/png", big).andExpect(status().isUnprocessableEntity());

        mockMvc.perform(get(PROFILE).with(bearer(token))).andExpect(jsonPath("$.hasAvatar").value(false));
    }

    @Test
    @DisplayName("el seed no crea otro usuario si ya existe uno")
    void seedIdempotente() {
        assertThat(seedAdmin.execute("otro.admin", "Clave-123456")).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM app_user", Integer.class)).isEqualTo(1);
    }
}
