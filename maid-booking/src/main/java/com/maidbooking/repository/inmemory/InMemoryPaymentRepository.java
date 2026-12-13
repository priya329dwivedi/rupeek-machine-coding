package com.maidbooking.repository.inmemory;

import com.maidbooking.domain.payment.Payment;
import com.maidbooking.repository.PaymentRepository;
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

    public List<Payment> findByOccurrenceId(String occurrenceId) {
        return store.values().stream().filter(p -> p.getOccurrenceId().equals(occurrenceId)).toList();
    }

    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        return store.values().stream().filter(p -> idempotencyKey.equals(p.getIdempotencyKey())).findFirst();
    }
}
