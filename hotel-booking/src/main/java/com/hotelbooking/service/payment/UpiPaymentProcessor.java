package com.hotelbooking.service.payment;

import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.payment.PaymentMethod;
import org.springframework.stereotype.Component;

/** instrument = UPI id, e.g. name@okbank */
@Component
public class UpiPaymentProcessor implements PaymentProcessor {

    private final PaymentGateway gateway;

    public UpiPaymentProcessor(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public PaymentMethod method() {
        return PaymentMethod.UPI;
    }

    public GatewayResponse pay(String instrument, Money amount) {
        if (instrument == null || !instrument.matches("[\\w.-]+@\\w+")) {
            throw new ValidationException("invalid UPI id");
        }
        return gateway.charge(PaymentMethod.UPI, instrument, amount);
    }
}
