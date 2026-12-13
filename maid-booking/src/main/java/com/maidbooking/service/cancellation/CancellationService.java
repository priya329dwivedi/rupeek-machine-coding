package com.maidbooking.service.cancellation;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.booking.OccurrenceStatus;
import com.maidbooking.domain.common.InvalidStateTransitionException;
import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.ValidationException;
import com.maidbooking.domain.payment.Payment;
import com.maidbooking.domain.payment.PaymentStatus;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.booking.BookingService;
import com.maidbooking.service.cancellation.CancellationResult.CancelledVisit;
import com.maidbooking.service.payment.PaymentGateway;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cancels one visit, or every remaining visit of a booking (the "whole series").
 * Cancelling a visit frees the maid's slot automatically (it no longer blocks it);
 * a paid visit is refunded according to the CancellationPolicy.
 */
@Service
public class CancellationService {

    private final BookingService bookingService;
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final CancellationPolicy cancellationPolicy;
    private final Clock clock;

    public CancellationService(BookingService bookingService,
                               PaymentRepository paymentRepository,
                               PaymentGateway paymentGateway,
                               CancellationPolicy cancellationPolicy,
                               Clock clock) {
        this.bookingService = bookingService;
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.cancellationPolicy = cancellationPolicy;
        this.clock = clock;
    }

    /** Cancel a single visit. 409 if it is already cancelled/failed, 400 if it has started. */
    public CancellationResult cancelVisit(String bookingId, String occurrenceId) {
        Booking booking = bookingService.getBooking(bookingId);
        Occurrence visit = booking.getOccurrence(occurrenceId);
        LocalDateTime now = LocalDateTime.now(clock);
        if (hasStarted(visit, now)) {
            throw new ValidationException("Visit has already started; it can no longer be cancelled");
        }
        return result(bookingId, List.of(cancel(visit, now)));
    }

    /**
     * Cancel the whole booking: every visit that hasn't started and is still active.
     * Visits already done, started, cancelled or failed are left as they are.
     */
    public CancellationResult cancelBooking(String bookingId) {
        Booking booking = bookingService.getBooking(bookingId);
        LocalDateTime now = LocalDateTime.now(clock);
        List<CancelledVisit> cancelled = booking.getOccurrences().stream()
                .filter(visit -> visit.blocksSlot() && !hasStarted(visit, now))
                .map(visit -> cancel(visit, now))
                .toList();
        if (cancelled.isEmpty()) {
            throw new InvalidStateTransitionException("Booking has no upcoming visits to cancel");
        }
        return result(bookingId, cancelled);
    }

    // Same lock as payment, so a pay and a cancel on one visit can't interleave.
    private CancelledVisit cancel(Occurrence visit, LocalDateTime now) {
        synchronized (visit) {
            boolean wasPaid = visit.getStatus() == OccurrenceStatus.CONFIRMED;
            visit.cancel();   // throws 409 unless PENDING_PAYMENT or CONFIRMED

            Money refund = wasPaid ? cancellationPolicy.refundFor(visit, now) : Money.ZERO;
            if (!refund.equals(Money.ZERO)) {
                refund(visit, refund);
            }
            return new CancelledVisit(visit.getId(), visit.getSlot(), refund);
        }
    }

    private void refund(Occurrence visit, Money amount) {
        Payment payment = paymentRepository.findByOccurrenceId(visit.getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Confirmed visit without a successful payment"));
        paymentGateway.refund(payment.getGatewayTransactionId(), amount);
        payment.recordRefund(amount);
    }

    private static boolean hasStarted(Occurrence visit, LocalDateTime now) {
        return !now.isBefore(visit.getSlot().date().atTime(visit.getSlot().start()));
    }

    private static CancellationResult result(String bookingId, List<CancelledVisit> cancelled) {
        Money total = cancelled.stream().map(CancelledVisit::refund).reduce(Money.ZERO, Money::plus);
        return new CancellationResult(bookingId, cancelled, total);
    }
}
