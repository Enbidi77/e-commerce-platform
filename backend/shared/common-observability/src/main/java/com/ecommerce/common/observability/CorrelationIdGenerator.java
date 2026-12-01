package com.ecommerce.common.observability;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Validates incoming correlation/causation identifiers and generates safe fallbacks
 * to prevent log-forging or oversized header injection.
 */
public final class CorrelationIdGenerator {

    private static final int MAX_LENGTH = 64;
    private static final Pattern SAFE_TOKEN = Pattern.compile("^[A-Za-z0-9._:-]{1,64}$");

    private CorrelationIdGenerator() {
    }

    public static String resolveOrGenerate(String candidate) {
        if (isValid(candidate)) {
            return candidate.trim();
        }
        return UUID.randomUUID().toString();
    }

    public static String sanitizeOptional(String candidate) {
        if (isValid(candidate)) {
            return candidate.trim();
        }
        return null;
    }

    public static boolean isValid(String candidate) {
        if (candidate == null) {
            return false;
        }
        String trimmed = candidate.trim();
        return !trimmed.isEmpty()
                && trimmed.length() <= MAX_LENGTH
                && SAFE_TOKEN.matcher(trimmed).matches();
    }
}
