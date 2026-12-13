package com.maidbooking.repository;

import com.maidbooking.domain.payment.Payment;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository {
    Payment save(Payment payment);
    Optional<Payment> findById(String id);
    List<Payment> findByOccurrenceId(String occurrenceId);
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
}
