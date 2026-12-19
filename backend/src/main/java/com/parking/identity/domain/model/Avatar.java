package com.parking.identity.domain.model;

import com.parking.identity.domain.exception.InvalidAvatarException;

public record Avatar(byte[] data, String contentType) {

    public static final int MAX_BYTES = 512 * 1024;

    public static Avatar fromBytes(byte[] data) {
        if (data == null || data.length == 0) {
            throw new InvalidAvatarException("La imagen está vacía");
        }
        if (data.length > MAX_BYTES) {
            throw new InvalidAvatarException("La imagen supera el máximo de " + (MAX_BYTES / 1024) + " KB");
        }
        String type = detectType(data);
        if (type == null) {
            throw new InvalidAvatarException("Formato no permitido. Usá una imagen PNG, JPEG o WebP");
        }
        return new Avatar(data.clone(), type);
    }

    private static String detectType(byte[] d) {
        if (d.length >= 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
            && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "image/png";
        }
        if (d.length >= 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (d.length >= 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
            && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
