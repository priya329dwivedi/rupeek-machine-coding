package com.hotelbooking.repository.inmemory;

import com.hotelbooking.domain.payment.Payment;
import com.hotelbooking.repository.PaymentRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<String, Payment> store = new ConcurrentHashMap<>();

    public Payment save(Payment payment) {
        store.put(payment.getId(), payment);
        return payment;
    }

    public Optional<Payment> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Payment> findByBookingId(String bookingId) {
        return store.values().stream().filter(p -> p.getBookingId().equals(bookingId)).toList();
    }

    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        return store.values().stream().filter(p -> idempotencyKey.equals(p.getIdempotencyKey())).findFirst();
    }
}
