package com.sellora.common;

import java.util.List;

/**
 * Matches API_Documentation/components/schemas/common.yaml#/Page.
 */
public record PageResponse<T>(
        List<T> items,
        PageMeta pagination
) {
    public record PageMeta(
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}
