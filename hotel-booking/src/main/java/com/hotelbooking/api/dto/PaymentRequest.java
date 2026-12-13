package com.hotelbooking.api.dto;

import com.hotelbooking.domain.payment.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** instrument = card number / UPI id / wallet id, depending on method. */
public record PaymentRequest(@NotNull PaymentMethod method, @NotBlank String instrument) {
}
