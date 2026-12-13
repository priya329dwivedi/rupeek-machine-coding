package com.maidbooking.api;

import com.maidbooking.api.dto.PaymentRequest;
import com.maidbooking.domain.payment.Payment;
import com.maidbooking.service.payment.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /**
     * Pays for one visit. The returned payment's status (SUCCESS / FAILED) says what happened.
     * Send an Idempotency-Key header to make retries safe: a repeated key returns the original payment.
     */
    @PostMapping("/bookings/{bookingId}/occurrences/{occurrenceId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public Payment pay(@PathVariable String bookingId,
                       @PathVariable String occurrenceId,
                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                       @Valid @RequestBody PaymentRequest request) {
        return paymentService.pay(bookingId, occurrenceId, request.method(), request.instrument(), idempotencyKey);
    }
}
