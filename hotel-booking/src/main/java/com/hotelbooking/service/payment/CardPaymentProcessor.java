package com.hotelbooking.service.payment;

import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.payment.PaymentMethod;
import org.springframework.stereotype.Component;

/** instrument = 16-digit card number */
@Component
public class CardPaymentProcessor implements PaymentProcessor {

    private final PaymentGateway gateway;

    public CardPaymentProcessor(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public PaymentMethod method() {
        return PaymentMethod.CARD;
    }

    public GatewayResponse pay(String instrument, Money amount) {
        if (instrument == null || !instrument.matches("\\d{16}")) {
            throw new ValidationException("card number must be 16 digits");
        }
        return gateway.charge(PaymentMethod.CARD, instrument, amount);
    }
}
