package com.hotelbooking.domain.common;

public class InvalidStateTransitionException extends DomainException {
    public InvalidStateTransitionException(Enum<?> from, Enum<?> to) {
        super("Cannot move from " + from + " to " + to);
    }

    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
