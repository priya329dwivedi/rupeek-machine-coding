package com.maidbooking.service.payment;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.booking.OccurrenceStatus;
import com.maidbooking.domain.common.InvalidStateTransitionException;
import com.maidbooking.domain.common.ValidationException;
import com.maidbooking.domain.payment.Payment;
import com.maidbooking.domain.payment.PaymentMethod;
import com.maidbooking.domain.payment.PaymentStatus;
import com.maidbooking.repository.PaymentRepository;
import com.maidbooking.service.booking.BookingService;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Pays for ONE visit. A recurring booking's visits are paid one by one, so each visit is
 * confirmed, failed or refunded on its own.
 */
@Service
public class PaymentService {

    private final BookingService bookingService;
    private final PaymentRepository paymentRepository;
    private final Map<PaymentMethod, PaymentProcessor> processors;
    private final Clock clock;

    public PaymentService(BookingService bookingService,
                          PaymentRepository paymentRepository,
                          List<PaymentProcessor> processors,
                          Clock clock) {
        this.bookingService = bookingService;
        this.paymentRepository = paymentRepository;
        this.processors = processors.stream()
                .collect(Collectors.toMap(PaymentProcessor::method, Function.identity()));
        this.clock = clock;
    }

    /**
     * Success -> visit CONFIRMED. Decline -> visit PAYMENT_FAILED, which frees the maid's slot.
     * Invalid details (400) leave the visit PENDING_PAYMENT so the customer can retry.
     *
     * Idempotency: a repeated key returns the original Payment and charges nothing,
     * so a client can safely retry after a timeout.
     */
    public Payment pay(String bookingId, String occurrenceId, PaymentMethod method,
                       String instrument, String idempotencyKey) {
        Booking booking = bookingService.getBooking(bookingId);
        Occurrence occurrence = booking.getOccurrence(occurrenceId);
        PaymentProcessor processor = processorFor(method);

        // One payment at a time per visit, so a double-click can't charge twice.
        synchronized (occurrence) {
            Optional<Payment> previous = findPrevious(idempotencyKey, occurrenceId);
            if (previous.isPresent()) {
                return previous.get();
            }
            if (occurrence.getStatus() != OccurrenceStatus.PENDING_PAYMENT) {
                throw new InvalidStateTransitionException(
                        "Visit is " + occurrence.getStatus() + "; only PENDING_PAYMENT visits can be paid");
            }
            if (hasStarted(occurrence)) {
                throw new ValidationException("Visit has already started; it can no longer be paid");
            }

            GatewayResponse response = processor.pay(instrument, occurrence.getAmount());
            PaymentStatus status = response.success() ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
            Payment payment = paymentRepository.save(new Payment(bookingId, occurrenceId, method,
                    occurrence.getAmount(), status, response.transactionId(), idempotencyKey));

            if (response.success()) {
                occurrence.confirm();
            } else {
                occurrence.markPaymentFailed();
            }
            return payment;
        }
    }

    private Optional<Payment> findPrevious(String idempotencyKey, String occurrenceId) {
        if (idempotencyKey == null) {
            return Optional.empty();
        }
        Optional<Payment> previous = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (previous.isPresent() && !previous.get().getOccurrenceId().equals(occurrenceId)) {
            throw new ValidationException("Idempotency-Key was already used for a different visit");
        }
        return previous;
    }

    private boolean hasStarted(Occurrence occurrence) {
        LocalDateTime start = occurrence.getSlot().date().atTime(occurrence.getSlot().start());
        return !LocalDateTime.now(clock).isBefore(start);
    }

    private PaymentProcessor processorFor(PaymentMethod method) {
        PaymentProcessor processor = processors.get(method);
        if (processor == null) {
            throw new ValidationException("Unsupported payment method: " + method);
        }
        return processor;
    }
}
