package com.hotelbooking.domain.common;

/** Root of all business-rule violations. The API layer maps these to HTTP errors. */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
