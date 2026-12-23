package com.sellora.common;

import java.util.UUID;

/**
 * Generates opaque prefixed string IDs (e.g. usr-..., str-..., prd-...).
 */
public final class IdGenerator {
    private IdGenerator() {
    }

    public static String nextId(String prefix) {
        String compact = UUID.randomUUID().toString().replace("-", "");
        return prefix + "-" + compact;
    }
}
