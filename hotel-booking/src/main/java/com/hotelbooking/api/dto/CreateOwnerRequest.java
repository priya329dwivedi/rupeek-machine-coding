package com.hotelbooking.api.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateOwnerRequest(@NotBlank String name) {
}
