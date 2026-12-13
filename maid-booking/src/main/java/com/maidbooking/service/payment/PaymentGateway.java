package com.maidbooking.service.payment;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.payment.PaymentMethod;

/** Our own abstraction over the third-party gateway (Razorpay, Stripe, ...). */
public interface PaymentGateway {
    GatewayResponse charge(PaymentMethod method, String instrument, Money amount);

    /** Refunds (part of) an earlier successful charge back to the original instrument. */
    boolean refund(String transactionId, Money amount);
}
