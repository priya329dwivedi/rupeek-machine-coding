package com.maidbooking.domain.booking;

import com.maidbooking.domain.common.InvalidStateTransitionException;
import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;

import java.util.UUID;

/**
 * One visit of a booking. Instant and scheduled bookings have one; recurring ones have many.
 * Each visit is paid and cancelled on its own.
 */
public class Occurrence {

    private final String id = UUID.randomUUID().toString();
    private final TimeSlot slot;
    private final Money amount;
    private OccurrenceStatus status = OccurrenceStatus.PENDING_PAYMENT;

    public Occurrence(TimeSlot slot, Money amount) {
        this.slot = slot;
        this.amount = amount;
    }

    public void confirm() { moveTo(OccurrenceStatus.CONFIRMED); }
    public void markPaymentFailed() { moveTo(OccurrenceStatus.PAYMENT_FAILED); }
    public void cancel() { moveTo(OccurrenceStatus.CANCELLED); }

    public boolean blocksSlot() {
        return status.blocksSlot();
    }

    private void moveTo(OccurrenceStatus next) {
        if (status == next) {
            throw new InvalidStateTransitionException("Visit is already " + status);
        }
        if (!status.canMoveTo(next)) {
            throw new InvalidStateTransitionException(status, next);
        }
        status = next;
    }

    public String getId() { return id; }
    public TimeSlot getSlot() { return slot; }
    public Money getAmount() { return amount; }
    public OccurrenceStatus getStatus() { return status; }
}
