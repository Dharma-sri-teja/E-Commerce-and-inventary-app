package com.kestrelcommerce.platform.common;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String errorCode,
        String message,
        String path,
        String requestId,
        Map<String, String> fieldErrors
) {
}
