package com.hotelbooking.service.payment;

import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.payment.PaymentMethod;

/** Our own abstraction over the third-party gateway (Razorpay, Stripe, ...). */
public interface PaymentGateway {
    GatewayResponse charge(PaymentMethod method, String instrument, Money amount);

    /** Refunds (part of) an earlier successful charge back to the original instrument. */
    boolean refund(String transactionId, Money amount);
}
