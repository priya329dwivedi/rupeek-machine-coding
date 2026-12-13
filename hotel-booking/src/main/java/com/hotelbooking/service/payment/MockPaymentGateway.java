package com.hotelbooking.service.payment;

import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.payment.PaymentMethod;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * Fake gateway. Approves everything except a few "test decline" instruments,
 * so the failure path can be exercised (similar to Stripe's test cards).
 */
@Component
public class MockPaymentGateway implements PaymentGateway {

    public static final Set<String> DECLINED_INSTRUMENTS =
            Set.of("4000000000000002", "fail@upi", "fail-wallet");

    public GatewayResponse charge(PaymentMethod method, String instrument, Money amount) {
        if (DECLINED_INSTRUMENTS.contains(instrument)) {
            return new GatewayResponse(false, null);
        }
        return new GatewayResponse(true, "txn_" + UUID.randomUUID());
    }

    public boolean refund(String transactionId, Money amount) {
        return true;
    }
}
