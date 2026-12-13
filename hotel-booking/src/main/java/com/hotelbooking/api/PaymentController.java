package com.hotelbooking.api;

import com.hotelbooking.api.dto.PaymentRequest;
import com.hotelbooking.domain.payment.Payment;
import com.hotelbooking.service.payment.PaymentService;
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
     * Returns the payment record; its status (SUCCESS / FAILED) says what happened.
     * Send an Idempotency-Key header to make retries safe: a repeated key returns the original payment.
     */
    @PostMapping("/bookings/{bookingId}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public Payment pay(@PathVariable String bookingId,
                       @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                       @Valid @RequestBody PaymentRequest request) {
        return paymentService.pay(bookingId, request.method(), request.instrument(), idempotencyKey);
    }
}
