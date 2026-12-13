package com.hotelbooking.service.payment;

public record GatewayResponse(boolean success, String transactionId) {
}
