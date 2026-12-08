package com.vishal.nexus.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorDetails(
        String code,
        int status,
        String path,
        Map<String, String> fieldErrors
) {
    public static ErrorDetails of(String code, int status, String path) {
        return new ErrorDetails(code, status, path, Map.of());
    }
}
