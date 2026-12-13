package com.hotelbooking.domain;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.booking.BookingStatus;
import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.InvalidStateTransitionException;
import com.hotelbooking.domain.common.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingStateTest {

    private Booking booking;

    @BeforeEach
    void setUp() {
        DateRange stay = new DateRange(LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 12));
        booking = new Booking("guest-1", "prop-1", "rt-1", stay, 2, Money.of(5000));
    }

    @Test
    void startsPendingPayment() {
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void confirmedBookingCanBeCancelled() {
        booking.confirm();
        booking.cancel();
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void cancelledBookingCannotBeConfirmed() {
        booking.cancel();
        assertThatThrownBy(booking::confirm).isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void failedPaymentIsTerminal() {
        booking.markPaymentFailed();
        assertThatThrownBy(booking::confirm).isInstanceOf(InvalidStateTransitionException.class);
        assertThatThrownBy(booking::cancel).isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void cannotConfirmTwice() {
        booking.confirm();
        assertThatThrownBy(booking::confirm).isInstanceOf(InvalidStateTransitionException.class);
    }
}
