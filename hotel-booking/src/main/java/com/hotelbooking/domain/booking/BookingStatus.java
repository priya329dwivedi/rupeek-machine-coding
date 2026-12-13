package com.hotelbooking.domain.booking;

/**
 * PENDING_PAYMENT -> CONFIRMED -> CANCELLED
 * PENDING_PAYMENT -> PAYMENT_FAILED
 * PENDING_PAYMENT -> CANCELLED (guest abandons before paying)
 */
public enum BookingStatus {
    PENDING_PAYMENT, CONFIRMED, PAYMENT_FAILED, CANCELLED;

    public boolean canMoveTo(BookingStatus next) {
        return switch (this) {
            case PENDING_PAYMENT -> next == CONFIRMED || next == PAYMENT_FAILED || next == CANCELLED;
            case CONFIRMED -> next == CANCELLED;
            case PAYMENT_FAILED, CANCELLED -> false;
        };
    }
}
