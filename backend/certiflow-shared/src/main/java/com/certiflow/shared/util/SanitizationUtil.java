package com.certiflow.shared.util;

public final class SanitizationUtil {

    private static final int MAX_FILENAME_LENGTH = 255;
    private static final String SAFE_PATTERN = "[^a-zA-Z0-9._-]";

    private SanitizationUtil() {}

    public static String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "unnamed";
        }

        String sanitized = filename.trim();

        sanitized = sanitized.replaceAll("[/\\\\]", "_");
        sanitized = sanitized.replaceAll("\\.\\.", "_");
        sanitized = sanitized.replaceAll("~", "_");
        sanitized = sanitized.replaceAll("\\s+", "_");

        sanitized = sanitized.replaceAll(SAFE_PATTERN, "_");

        if (sanitized.length() > MAX_FILENAME_LENGTH) {
            int extIndex = sanitized.lastIndexOf('.');
            if (extIndex > 0 && extIndex < MAX_FILENAME_LENGTH - 10) {
                String name = sanitized.substring(0, extIndex);
                String ext = sanitized.substring(extIndex);
                name = name.substring(0, Math.min(name.length(), MAX_FILENAME_LENGTH - ext.length()));
                sanitized = name + ext;
            } else {
                sanitized = sanitized.substring(0, MAX_FILENAME_LENGTH);
            }
        }

        if (sanitized.isEmpty() || sanitized.equals(".") || sanitized.equals("..")) {
            return "unnamed";
        }

        return sanitized;
    }

    public static String sanitizePathSegment(String segment) {
        if (segment == null || segment.isBlank()) {
            return "unknown";
        }
        return segment.trim()
            .replaceAll("[/\\\\]", "_")
            .replaceAll("\\.\\.", "_")
            .replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public static boolean isValidFilename(String filename) {
        if (filename == null || filename.isBlank()) return false;
        if (filename.length() > MAX_FILENAME_LENGTH) return false;
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) return false;
        return true;
    }
}
