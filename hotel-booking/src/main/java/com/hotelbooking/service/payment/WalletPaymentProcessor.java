package com.hotelbooking.service.payment;

import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.payment.PaymentMethod;
import org.springframework.stereotype.Component;

/** instrument = wallet id */
@Component
public class WalletPaymentProcessor implements PaymentProcessor {

    private final PaymentGateway gateway;

    public WalletPaymentProcessor(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public PaymentMethod method() {
        return PaymentMethod.WALLET;
    }

    public GatewayResponse pay(String instrument, Money amount) {
        if (instrument == null || instrument.isBlank()) {
            throw new ValidationException("wallet id is required");
        }
        return gateway.charge(PaymentMethod.WALLET, instrument, amount);
    }
}
