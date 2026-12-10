package com.eventsphere.common.util;

import java.util.Locale;

/**
 * Checks that a file's leading bytes match its extension. The client's Content-Type header cannot be trusted.
 */
public final class FileSignatures {

    /** Number of leading bytes needed by {@link #matches}. */
    public static final int HEADER_LENGTH = 12;

    private FileSignatures() {
    }

    public static boolean matches(String extension, byte[] header) {
        if (extension == null || header == null) {
            return false;
        }
        return switch (extension.toLowerCase(Locale.ROOT)) {
            case "png" -> hasBytes(header, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
            case "jpg", "jpeg" -> hasBytes(header, 0, 0xFF, 0xD8, 0xFF);
            case "webp" -> hasBytes(header, 0, 'R', 'I', 'F', 'F') && hasBytes(header, 8, 'W', 'E', 'B', 'P');
            case "pdf" -> hasBytes(header, 0, '%', 'P', 'D', 'F', '-');
            default -> false;
        };
    }

    private static boolean hasBytes(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (data[offset + i] != (byte) expected[i]) {
                return false;
            }
        }
        return true;
    }
}
