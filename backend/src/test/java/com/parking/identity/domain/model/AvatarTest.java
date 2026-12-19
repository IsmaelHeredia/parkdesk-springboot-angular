package com.parking.identity.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.parking.identity.domain.exception.InvalidAvatarException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AvatarTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    @Test
    @DisplayName("detecta PNG, JPEG y WebP por sus bytes")
    void detectaFormatos() {
        assertThat(Avatar.fromBytes(PNG).contentType()).isEqualTo("image/png");
        assertThat(Avatar.fromBytes(JPEG).contentType()).isEqualTo("image/jpeg");
        assertThat(Avatar.fromBytes(WEBP).contentType()).isEqualTo("image/webp");
    }

    @Test
    @DisplayName("rechaza SVG, texto y archivos vacíos")
    void rechazaFormatos() {
        byte[] svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> Avatar.fromBytes(svg)).isInstanceOf(InvalidAvatarException.class);
        assertThatThrownBy(() -> Avatar.fromBytes("hola".getBytes(StandardCharsets.UTF_8)))
            .isInstanceOf(InvalidAvatarException.class);
        assertThatThrownBy(() -> Avatar.fromBytes(new byte[0])).isInstanceOf(InvalidAvatarException.class);
        assertThatThrownBy(() -> Avatar.fromBytes(null)).isInstanceOf(InvalidAvatarException.class);
    }

    @Test
    @DisplayName("rechaza imágenes de más de 512 KB aunque el formato sea válido")
    void rechazaGrandes() {
        byte[] big = new byte[Avatar.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        assertThatThrownBy(() -> Avatar.fromBytes(big)).isInstanceOf(InvalidAvatarException.class);
    }
}
