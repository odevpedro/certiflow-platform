package com.certiflow.shared.util;

public final class SanitizationUtil {

    /** Maximum length of a normalized filename. */
    private static final int MAX_FILENAME_LENGTH = 255;
    /** Length reserved for the last suffix, including its dot. */
    private static final int MAX_EXTENSION_LENGTH = 10;
    /** Characters replaced in normalized filenames. */
    private static final String SAFE_PATTERN = "[^a-zA-Z0-9._-]";

    private SanitizationUtil() {
    }

    /**
     * Normalize an upload name and preserve a short extension.
     *
     * @param filename name supplied for the file
     * @return normalized filename or a fallback name
     */
    public static String sanitizeFilename(final String filename) {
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
            if (extIndex > 0
                    && sanitized.length() - extIndex <= MAX_EXTENSION_LENGTH) {
                String name = sanitized.substring(0, extIndex);
                String ext = sanitized.substring(extIndex);
                int available = MAX_FILENAME_LENGTH - ext.length();
                name = name.substring(0, available);
                sanitized = name + ext;
            } else {
                sanitized = sanitized.substring(0, MAX_FILENAME_LENGTH);
            }
        }

        if (sanitized.isEmpty() || sanitized.equals(".")
                || sanitized.equals("..")) {
            return "unnamed";
        }

        return sanitized;
    }

    /**
     * Replace path separators and unsafe characters in one segment.
     *
     * @param segment one part of the object key
     * @return safe segment or a fallback name
     */
    public static String sanitizePathSegment(final String segment) {
        if (segment == null || segment.isBlank()) {
            return "unknown";
        }
        return segment.trim()
            .replaceAll("[/\\\\]", "_")
            .replaceAll("\\.\\.", "_")
            .replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    /**
     * Check length and reject path separators and parent traversal.
     *
     * @param filename name supplied for the file
     * @return true when the filename passes validation
     */
    public static boolean isValidFilename(final String filename) {
        if (filename == null || filename.isBlank()) {
            return false;
        }
        if (filename.length() > MAX_FILENAME_LENGTH) {
            return false;
        }
        if (filename.contains("..") || filename.contains("/")
                || filename.contains("\\")) {
            return false;
        }
        return true;
    }
}
