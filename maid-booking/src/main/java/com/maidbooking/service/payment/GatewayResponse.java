package com.maidbooking.service.payment;

public record GatewayResponse(boolean success, String transactionId) {
}
