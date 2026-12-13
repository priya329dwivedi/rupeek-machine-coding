package com.hotelbooking.domain.booking;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.InvalidStateTransitionException;
import com.hotelbooking.domain.common.Money;

import java.util.UUID;

/** One room of a room type for a date range. Status changes only via confirm/fail/cancel. */
public class Booking {

    private final String id = UUID.randomUUID().toString();
    private final String guestId;
    private final String propertyId;
    private final String roomTypeId;
    private final DateRange stay;
    private final int guests;
    private final Money amount;
    private BookingStatus status = BookingStatus.PENDING_PAYMENT;

    public Booking(String guestId, String propertyId, String roomTypeId,
                   DateRange stay, int guests, Money amount) {
        this.guestId = guestId;
        this.propertyId = propertyId;
        this.roomTypeId = roomTypeId;
        this.stay = stay;
        this.guests = guests;
        this.amount = amount;
    }

    public void confirm() { moveTo(BookingStatus.CONFIRMED); }
    public void markPaymentFailed() { moveTo(BookingStatus.PAYMENT_FAILED); }
    public void cancel() { moveTo(BookingStatus.CANCELLED); }

    private void moveTo(BookingStatus next) {
        if (status == next) {
            throw new InvalidStateTransitionException("Booking is already " + status);
        }
        if (!status.canMoveTo(next)) {
            throw new InvalidStateTransitionException(status, next);
        }
        status = next;
    }

    public String getId() { return id; }
    public String getGuestId() { return guestId; }
    public String getPropertyId() { return propertyId; }
    public String getRoomTypeId() { return roomTypeId; }
    public DateRange getStay() { return stay; }
    public int getGuests() { return guests; }
    public Money getAmount() { return amount; }
    public BookingStatus getStatus() { return status; }
}
