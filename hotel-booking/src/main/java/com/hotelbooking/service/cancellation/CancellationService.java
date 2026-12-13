package com.hotelbooking.service.cancellation;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.booking.BookingStatus;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.payment.Payment;
import com.hotelbooking.domain.payment.PaymentStatus;
import com.hotelbooking.repository.PaymentRepository;
import com.hotelbooking.service.BookingService;
import com.hotelbooking.service.InventoryService;
import com.hotelbooking.service.payment.PaymentGateway;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class CancellationService {

    private final BookingService bookingService;
    private final InventoryService inventoryService;
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final CancellationPolicy cancellationPolicy;

    public CancellationService(BookingService bookingService,
                               InventoryService inventoryService,
                               PaymentRepository paymentRepository,
                               PaymentGateway paymentGateway,
                               CancellationPolicy cancellationPolicy) {
        this.bookingService = bookingService;
        this.inventoryService = inventoryService;
        this.paymentRepository = paymentRepository;
        this.paymentGateway = paymentGateway;
        this.cancellationPolicy = cancellationPolicy;
    }

    /**
     * Cancels a PENDING_PAYMENT or CONFIRMED booking, releases the room, and refunds a
     * confirmed booking according to the policy. An unpaid booking has nothing to refund.
     */
    public CancellationResult cancel(String bookingId) {
        Booking booking = bookingService.getBooking(bookingId);
        LocalDate today = LocalDate.now();

        // Same lock as payment, so a cancel and a pay on one booking can't interleave.
        synchronized (booking) {
            if (today.isAfter(booking.getStay().checkIn())) {
                throw new ValidationException("Cannot cancel after the check-in date");
            }
            boolean wasPaid = booking.getStatus() == BookingStatus.CONFIRMED;

            booking.cancel();   // throws 409 if not PENDING_PAYMENT / CONFIRMED
            inventoryService.release(booking.getRoomTypeId(), booking.getStay());

            Money refund = wasPaid ? cancellationPolicy.refundFor(booking, today) : Money.ZERO;
            if (!refund.equals(Money.ZERO)) {
                refund(booking, refund);
            }
            return new CancellationResult(booking.getId(), booking.getStatus(), refund);
        }
    }

    private void refund(Booking booking, Money amount) {
        Payment payment = paymentRepository.findByBookingId(booking.getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Confirmed booking without a successful payment"));
        paymentGateway.refund(payment.getGatewayTransactionId(), amount);
        payment.recordRefund(amount);
    }
}
