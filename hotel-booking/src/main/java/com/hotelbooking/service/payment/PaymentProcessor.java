package com.hotelbooking.service.payment;

import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.payment.PaymentMethod;

/**
 * One way of paying (Strategy). Each method validates its own details and charges via the gateway.
 * To add a new method (e.g. NetBanking): add an enum value and one new @Component class.
 */
public interface PaymentProcessor {
    PaymentMethod method();
    GatewayResponse pay(String instrument, Money amount);
}
