package com.hotelbooking.service.payment;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.booking.BookingStatus;
import com.hotelbooking.domain.common.InvalidStateTransitionException;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.payment.Payment;
import com.hotelbooking.domain.payment.PaymentMethod;
import com.hotelbooking.domain.payment.PaymentStatus;
import com.hotelbooking.repository.PaymentRepository;
import com.hotelbooking.service.BookingService;
import com.hotelbooking.service.InventoryService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private final BookingService bookingService;
    private final InventoryService inventoryService;
    private final PaymentRepository paymentRepository;
    private final Map<PaymentMethod, PaymentProcessor> processors;

    public PaymentService(BookingService bookingService,
                          InventoryService inventoryService,
                          PaymentRepository paymentRepository,
                          List<PaymentProcessor> processors) {
        this.bookingService = bookingService;
        this.inventoryService = inventoryService;
        this.paymentRepository = paymentRepository;
        this.processors = processors.stream()
                .collect(Collectors.toMap(PaymentProcessor::method, Function.identity()));
    }

    /**
     * Charges the booking amount. Success -> booking CONFIRMED.
     * Decline -> booking PAYMENT_FAILED and the room is released.
     * Invalid details (400) leave the booking PENDING so the guest can retry.
     *
     * Idempotency: if the client sends a key it already used, the original Payment is returned
     * and nothing is charged again - so a client can safely retry after a timeout.
     */
    public Payment pay(String bookingId, PaymentMethod method, String instrument, String idempotencyKey) {
        Booking booking = bookingService.getBooking(bookingId);
        PaymentProcessor processor = processorFor(method);

        // One payment at a time per booking, so a double-click can't charge twice.
        synchronized (booking) {
            Optional<Payment> previous = findPrevious(idempotencyKey, bookingId);
            if (previous.isPresent()) {
                return previous.get();
            }
            if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
                throw new InvalidStateTransitionException(
                        "Booking is " + booking.getStatus() + "; only PENDING_PAYMENT bookings can be paid");
            }

            GatewayResponse response = processor.pay(instrument, booking.getAmount());
            PaymentStatus status = response.success() ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
            Payment payment = paymentRepository.save(
                    new Payment(bookingId, method, booking.getAmount(), status, response.transactionId(), idempotencyKey));

            if (response.success()) {
                booking.confirm();
            } else {
                booking.markPaymentFailed();
                inventoryService.release(booking.getRoomTypeId(), booking.getStay());
            }
            return payment;
        }
    }

    private Optional<Payment> findPrevious(String idempotencyKey, String bookingId) {
        if (idempotencyKey == null) {
            return Optional.empty();
        }
        Optional<Payment> previous = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (previous.isPresent() && !previous.get().getBookingId().equals(bookingId)) {
            throw new ValidationException("Idempotency-Key was already used for a different booking");
        }
        return previous;
    }

    private PaymentProcessor processorFor(PaymentMethod method) {
        PaymentProcessor processor = processors.get(method);
        if (processor == null) {
            throw new ValidationException("Unsupported payment method: " + method);
        }
        return processor;
    }
}
