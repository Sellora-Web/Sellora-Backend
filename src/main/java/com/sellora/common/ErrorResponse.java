package com.sellora.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Matches API_Documentation/components/schemas/common.yaml#/Error.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        String code,
        String message,
        List<FieldErrorItem> fieldErrors
) {
    public ErrorResponse(String code, String message) {
        this(code, message, null);
    }

    public record FieldErrorItem(String field, String message) {
    }
}
