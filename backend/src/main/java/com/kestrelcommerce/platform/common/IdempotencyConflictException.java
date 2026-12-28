package com.kestrelcommerce.platform.common;

public class IdempotencyConflictException extends ConflictException {
    public IdempotencyConflictException(String message) {
        super("IDEMPOTENCY_CONFLICT", message);
    }
}
