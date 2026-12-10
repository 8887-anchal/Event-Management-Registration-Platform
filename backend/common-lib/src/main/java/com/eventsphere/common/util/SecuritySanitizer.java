package com.eventsphere.common.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Security and sanitization helpers shared across microservices.
 */
public final class SecuritySanitizer {

    private static final Pattern NON_LATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]+");
    private static final Pattern MULTI_DASH = Pattern.compile("-{2,}");

    private SecuritySanitizer() {
    }

    /**
     * Prevents CSV formula injection (Excel/Sheets DDE attacks) and applies RFC-4180 escaping.
     */
    public static String sanitizeCsvCell(String raw) {
        if (raw == null) {
            return "\"\"";
        }
        String value = raw;
        if (!value.isEmpty()) {
            char first = value.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                value = "'" + value;
            }
        }
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    /**
     * Blocks javascript:, vbscript:, and unsafe data: URI schemes in user-provided links.
     */
    public static boolean isSafeHttpOrRelativeUrl(String url) {
        if (url == null || url.isBlank()) {
            return true;
        }
        String trimmed = url.trim().toLowerCase(Locale.ROOT);
        if (trimmed.startsWith("/")) {
            return !trimmed.startsWith("//");
        }
        return trimmed.startsWith("https://") || trimmed.startsWith("http://");
    }

    /**
     * Produces a URL-safe lowercase slug from an arbitrary title.
     */
    public static String slugify(String input) {
        if (input == null || input.isBlank()) {
            return "event";
        }
        String noWhitespace = WHITESPACE.matcher(input.trim()).replaceAll("-");
        String normalized = Normalizer.normalize(noWhitespace, Normalizer.Form.NFD);
        String slug = NON_LATIN.matcher(normalized).replaceAll("");
        slug = MULTI_DASH.matcher(slug).replaceAll("-").toLowerCase(Locale.ROOT);
        slug = slug.replaceAll("^-|-$", "");
        return slug.isEmpty() ? "event" : slug;
    }

    /**
     * Validates an uploaded filename extension against an allowlist and rejects path traversal.
     */
    public static String extractSafeExtension(String originalFilename, String... allowedExtensions) {
        if (originalFilename == null || originalFilename.contains("..") || originalFilename.contains("/") || originalFilename.contains("\\")) {
            throw new IllegalArgumentException("Invalid filename");
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0 || dot == originalFilename.length() - 1) {
            throw new IllegalArgumentException("File extension is required");
        }
        String ext = originalFilename.substring(dot + 1).toLowerCase(Locale.ROOT);
        for (String allowed : allowedExtensions) {
            if (allowed.equalsIgnoreCase(ext)) {
                return ext;
            }
        }
        throw new IllegalArgumentException("Unsupported file type: ." + ext);
    }
}
