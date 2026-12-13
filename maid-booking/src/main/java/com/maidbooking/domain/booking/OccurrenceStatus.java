package com.maidbooking.domain.booking;

/**
 * Lifecycle of one visit:
 * PENDING_PAYMENT -> CONFIRMED -> CANCELLED
 * PENDING_PAYMENT -> PAYMENT_FAILED
 * PENDING_PAYMENT -> CANCELLED
 */
public enum OccurrenceStatus {
    PENDING_PAYMENT, CONFIRMED, PAYMENT_FAILED, CANCELLED;

    public boolean canMoveTo(OccurrenceStatus next) {
        return switch (this) {
            case PENDING_PAYMENT -> next == CONFIRMED || next == PAYMENT_FAILED || next == CANCELLED;
            case CONFIRMED -> next == CANCELLED;
            case PAYMENT_FAILED, CANCELLED -> false;
        };
    }

    /** Pending and confirmed visits keep the maid's slot busy. */
    public boolean blocksSlot() {
        return this == PENDING_PAYMENT || this == CONFIRMED;
    }
}
