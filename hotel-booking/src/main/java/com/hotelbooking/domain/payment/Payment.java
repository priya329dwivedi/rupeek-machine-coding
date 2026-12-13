package com.hotelbooking.domain.payment;

import com.hotelbooking.domain.common.Money;

import java.util.UUID;

/** Record of one payment attempt for a booking. */
public class Payment {

    private final String id = UUID.randomUUID().toString();
    private final String bookingId;
    private final PaymentMethod method;
    private final Money amount;
    private final PaymentStatus status;
    private final String gatewayTransactionId;
    private final String idempotencyKey;
    private Money refundedAmount = Money.ZERO;

    public Payment(String bookingId, PaymentMethod method, Money amount,
                   PaymentStatus status, String gatewayTransactionId, String idempotencyKey) {
        this.bookingId = bookingId;
        this.method = method;
        this.amount = amount;
        this.status = status;
        this.gatewayTransactionId = gatewayTransactionId;
        this.idempotencyKey = idempotencyKey;
    }

    public void recordRefund(Money amount) {
        this.refundedAmount = amount;
    }

    public String getId() { return id; }
    public String getBookingId() { return bookingId; }
    public PaymentMethod getMethod() { return method; }
    public Money getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public String getGatewayTransactionId() { return gatewayTransactionId; }
    public Money getRefundedAmount() { return refundedAmount; }
    public String getIdempotencyKey() { return idempotencyKey; }
}
